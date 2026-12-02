package mod.azure.azurelib.render.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;
import java.util.function.ToIntFunction;

import mod.azure.azurelib.cache.texture.AnimatableTexture;
import mod.azure.azurelib.cache.texture.AzAbstractTexture;
import mod.azure.azurelib.cache.texture.AzGlowCoverage;
import mod.azure.azurelib.core.object.Color;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.AzBufferSource;
import mod.azure.azurelib.render.AzRendererPipelineContext;
import mod.azure.azurelib.util.client.ClientUtils;

/**
 * A {@link AzRenderLayer} dedicated to rendering the auto-generated glow layer functionality provided by AzureLib. This
 * utilizes texture files with the <i>_glowing</i> suffix to create glowing effects for models.
 * <p>
 * The glow can be tinted by passing a color (or a function of the render context) to the constructor:
 * </p>
 *
 * <pre>{@code
 * .addRenderLayer(new AzAutoGlowingLayer<>(Color.RED))
 * .addRenderLayer(new AzAutoGlowingLayer<>(context -> isAngry(context.animatable()) ? 0xFFFF4040 : 0xFFFFFFFF))
 * }</pre>
 * <p>
 * The tint is an ARGB color multiplied with the renderer's own color, so white leaves the glow untouched and lower
 * alpha fades the glow out. Tinting works best on white or gray glow textures, since the tint multiplies the texture's
 * colors.
 * </p>
 */
public class AzAutoGlowingLayer<K, T> implements AzRenderLayer<K, T> {

    private static final int NO_TINT = 0xFFFFFFFF;

    @Nullable
    private Function<AzRendererPipelineContext<K, T>, Identifier> textureProvider;

    @Nullable
    private Identifier activeGlowTexture;

    private final boolean customRenderType = overridesDetermineRenderType(getClass());

    @Nullable
    private final ToIntFunction<AzRendererPipelineContext<K, T>> glowColor;

    /**
     * Creates a glow layer that renders the glow texture with the renderer's normal color.
     */
    public AzAutoGlowingLayer() {
        this.glowColor = null;
    }

    /**
     * Creates a glow layer tinted with a fixed color.
     *
     * @param glowColor The color to tint the glow with
     */
    public AzAutoGlowingLayer(Color glowColor) {
        var argb = glowColor.argbInt();
        this.glowColor = argb == NO_TINT ? null : context -> argb;
    }

    /**
     * Creates a glow layer whose tint is computed every frame, e.g. to change or pulse the glow based on the
     * animatable's state.
     *
     * @param glowColor Returns the ARGB color to tint the glow with for the given render context
     */
    public AzAutoGlowingLayer(@Nullable ToIntFunction<AzRendererPipelineContext<K, T>> glowColor) {
        this.glowColor = glowColor;
    }

    @Override
    public void preRender(AzRendererPipelineContext<K, T> context) {}

    @Override
    public void render(AzRendererPipelineContext<K, T> context) {
        var renderPipeline = context.rendererPipeline();
        var prevRenderType = context.renderType();
        var prevVertexConsumer = context.vertexConsumer();
        var prevRenderColor = context.renderColor();
        var prevPackedLight = context.packedLight();
        var previousGlowTexture = this.activeGlowTexture;
        this.activeGlowTexture = null;

        try {
            var renderType = determineRenderType(context);
            if (renderType == null)
                return;

            var filter = glowFilter(context);
            if (filter instanceof AzGlowCoverage coverage && coverage.isNothing())
                return;

            var tint = getGlowColor(context);
            if (tint != NO_TINT)
                context.setRenderColor(multiplyColors(prevRenderColor, tint));

            context.setRenderType(renderType);
            context.setPackedLight(getPackedLight(context));

            if (canReuseModelPass(context) && context.isModelPassMirrorable()) {
                context.multiBufferSource()
                    .mirror(
                        context.modelPassRenderType(),
                        context.modelPassStart(),
                        context.modelPassEnd(),
                        renderType,
                        context.packedLight(),
                        tint,
                        filter
                    );
            } else {
                context.setVertexConsumer(context.multiBufferSource().getBuffer(renderType));
                renderPipeline.reRender(context);
            }
        } finally {
            this.activeGlowTexture = previousGlowTexture;
            context.setRenderType(prevRenderType);
            context.setVertexConsumer(prevVertexConsumer);
            context.setRenderColor(prevRenderColor);
            context.setPackedLight(prevPackedLight);
        }
    }

    @Override
    public void renderForBone(AzRendererPipelineContext<K, T> context, AzBone bone) {}

    /**
     * The glow is drawn over the model's own surfaces, so it stays on top of the sorted model instead of being
     * interleaved with it.
     */
    @Override
    public boolean sortsTranslucency() {
        return false;
    }

    /**
     * Whether this layer may reuse the vertices of the main model pass instead of re-rendering the model. The renderer
     * still checks that the pass is reusable (no bone texture or render type overrides, nothing else drawn into the
     * model's render type). Override and return {@code false} if your renderer draws the glow pass differently from the
     * main pass, for example by hiding bones in {@code preRender} when re-rendering.
     *
     * @param context The current rendering context
     * @return {@code true} to allow reusing the model pass
     */
    protected boolean canReuseModelPass(AzRendererPipelineContext<K, T> context) {
        return true;
    }

    /**
     * Which quads of the model pass to re-submit for the glow, by their UVs. The default keeps only quads whose UV area
     * holds non-transparent pixels in the glowmask, since the rest draw nothing.
     * <p>
     * This assumes the glow is drawn with the glowmask of the renderer's texture. If a subclass overrides
     * {@link #determineRenderType} it may draw with something else, so the default returns {@code null} (keep every
     * quad) for those; override this as well to restore culling with the right texture.
     *
     * @param context The current rendering context
     * @return the filter, or {@code null} to keep every quad
     */
    protected @Nullable AzBufferSource.QuadFilter glowFilter(AzRendererPipelineContext<K, T> context) {
        if (customRenderType || !usesGeneratedGlowTexture())
            return null;

        var texture = this.activeGlowTexture;
        return texture == null ? null : AzGlowCoverage.get(texture);
    }

    public AzAutoGlowingLayer<K, T> withTexture(Identifier texture) {
        return withTexture(context -> texture);
    }

    public AzAutoGlowingLayer<K, T> withTexture(Function<AzRendererPipelineContext<K, T>, Identifier> provider) {
        this.textureProvider = provider;
        return this;
    }

    protected boolean hasTextureProvider() {
        return this.textureProvider != null;
    }

    protected boolean usesGeneratedGlowTexture() {
        return !hasTextureProvider();
    }

    protected @Nullable Identifier getProvidedTexture(AzRendererPipelineContext<K, T> context) {
        return this.textureProvider == null ? null : this.textureProvider.apply(context);
    }

    protected @Nullable Identifier getGlowTexture(AzRendererPipelineContext<K, T> context) {
        if (hasTextureProvider()) {
            var texture = getProvidedTexture(context);
            if (texture != null)
                AnimatableTexture.setAndUpdate(texture);
            return texture;
        }
        var base = context.rendererPipeline().config().textureLocation(context.currentEntity(), context.animatable());
        return base == null ? null : AzAbstractTexture.getEmissiveResource(base);
    }

    private static boolean overridesDetermineRenderType(Class<?> type) {
        for (
            var current = type; current != null && current != AzAutoGlowingLayer.class; current = current
                .getSuperclass()
        ) {
            try {
                current.getDeclaredMethod("determineRenderType", AzRendererPipelineContext.class);
                return true;
            } catch (NoSuchMethodException ignored) {}
        }

        return false;
    }

    /**
     * Returns the ARGB color to tint the glow with. It is multiplied with the renderer's own color, so
     * {@code 0xFFFFFFFF} means no tint. Uses the color given to the constructor by default; override to compute it some
     * other way.
     *
     * @param context The current rendering context
     * @return The ARGB tint for the glow
     */
    protected int getGlowColor(AzRendererPipelineContext<K, T> context) {
        return glowColor == null ? NO_TINT : glowColor.applyAsInt(context);
    }

    private static int multiplyColors(int a, int b) {
        var alpha = ((a >>> 24) * (b >>> 24) + 127) / 255;
        var red = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF) + 127) / 255;
        var green = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF) + 127) / 255;
        var blue = ((a & 0xFF) * (b & 0xFF) + 127) / 255;
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    /**
     * Calculates and returns the packed light value to be used in the rendering pipeline.
     *
     * @param context The rendering context that contains information about the current rendering pipeline, the
     *                animatable entity, and other rendering configurations.
     * @return The packed light value, typically used to determine the lighting conditions in rendering.
     */
    protected int getPackedLight(AzRendererPipelineContext<K, T> context) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    /**
     * Determines the appropriate RenderType for the animatable entity in the given rendering context. Handles special
     * cases such as invisibility, glowing appearance, and outline rendering.
     *
     * @param context The context containing the animatable and rendering configuration.
     * @return The appropriate RenderType for rendering the entity.
     */
    protected RenderType determineRenderType(AzRendererPipelineContext<K, T> context) {
        var animatable = context.animatable();
        var textureLocation = getGlowTexture(context);
        this.activeGlowTexture = textureLocation;
        if (textureLocation == null)
            return null;

        if (!(animatable instanceof Entity entity)) {
            return AzAbstractTexture.getRenderTypeForTexture(textureLocation, false);
        }

        var isInvisible = entity.isInvisible();
        var appearsGlowing = Minecraft.getInstance().shouldEntityAppearGlowing(entity);
        var isPlayerInvisible = entity.isInvisibleTo(ClientUtils.getClientPlayer());

        if (isInvisible) {
            if (!isPlayerInvisible) {
                return RenderTypes.entityTranslucent(textureLocation);
            }
            if (appearsGlowing) {
                return RenderTypes.outline(textureLocation);
            }
            return null;
        }

        if (appearsGlowing) {
            return AzAbstractTexture.getRenderTypeForTexture(textureLocation, true);
        }

        return AzAbstractTexture.getRenderTypeForTexture(textureLocation, false);
    }
}
