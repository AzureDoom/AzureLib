package mod.azure.azurelib.render.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;
import java.util.function.ToIntFunction;

import mod.azure.azurelib.cache.texture.AnimatableTexture;
import mod.azure.azurelib.cache.texture.AutoGlowingTexture;
import mod.azure.azurelib.cache.texture.AzGlowCoverage;
import mod.azure.azurelib.core.object.Color;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.AzQuadFilter;
import mod.azure.azurelib.render.AzRendererPipeline;
import mod.azure.azurelib.render.AzRendererPipelineContext;
import mod.azure.azurelib.util.client.ClientUtils;

/**
 * A {@link AzRenderLayer} dedicated to rendering the auto-generated glow layer functionality provided by AzureLib. This
 * utilizes texture files with the <i>_glowmask</i> suffix to create glowing effects for models.
 * <p>
 * The glow can be tinted by passing a color (or a function of the render context) to the constructor:
 * </p>
 *
 * <pre>
 * {@code
 * .addRenderLayer(new AzAutoGlowingLayer<>(Color.RED))
 * .addRenderLayer(new AzAutoGlowingLayer<>(context -> isAngry(context.animatable()) ? 0xFFFF4040 : 0xFFFFFFFF))
 * }
 * </pre>
 * <p>
 * The tint is an ARGB color multiplied with the renderer's own color, so white leaves the glow untouched and lower
 * alpha fades the glow out. Tinting works best on white or gray glow textures, since the tint multiplies the texture's
 * colors.
 * </p>
 */
public class AzAutoGlowingLayer<K, T> implements AzRenderLayer<K, T> {

    private static final int NO_TINT = 0xFFFFFFFF;

    /** Whether a subclass picks its own render type, in which case the glowmask coverage may not apply. */
    private final boolean customRenderType = overridesDetermineRenderType(getClass());

    @Nullable
    private final ToIntFunction<AzRendererPipelineContext<K, T>> glowColor;

    @Nullable
    private Function<AzRendererPipelineContext<K, T>, ResourceLocation> textureProvider;

    @Nullable
    private ResourceLocation activeGlowTexture;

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
        int argb = glowColor.getColor();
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
        AzRendererPipeline<K, T> renderPipeline = context.rendererPipeline();
        ResourceLocation previousGlowTexture = this.activeGlowTexture;
        this.activeGlowTexture = null;

        RenderType prevRenderType = context.renderType();
        VertexConsumer prevVertexConsumer = context.vertexConsumer();
        int prevPackedLight = context.packedLight();
        float prevRed = context.red();
        float prevGreen = context.green();
        float prevBlue = context.blue();
        float prevAlpha = context.alpha();

        try {
            RenderType renderType = determineRenderType(context);
            if (renderType != null) {
                int tint = getGlowColor(context);

                if (tint != NO_TINT) {
                    context.setRed(prevRed * ((tint >> 16) & 0xFF) / 255F);
                    context.setGreen(prevGreen * ((tint >> 8) & 0xFF) / 255F);
                    context.setBlue(prevBlue * (tint & 0xFF) / 255F);
                    context.setAlpha(prevAlpha * (tint >>> 24) / 255F);
                }

                AzQuadFilter filter = glowFilter(context);

                if (!(filter instanceof AzGlowCoverage && ((AzGlowCoverage) filter).isNothing())) {
                    context.setRenderType(renderType);
                    context.setPackedLight(getPackedLight(context));
                    context.setVertexConsumer(context.multiBufferSource().getBuffer(renderType));

                    AzQuadFilter prevFilter = context.quadFilter();
                    context.setQuadFilter(filter);

                    try {
                        renderPipeline.reRender(context);
                    } finally {
                        context.setQuadFilter(prevFilter);
                    }
                }
            }
        } finally {
            this.activeGlowTexture = previousGlowTexture;
            context.setRenderType(prevRenderType);
            context.setVertexConsumer(prevVertexConsumer);
            context.setPackedLight(prevPackedLight);
            context.setRed(prevRed);
            context.setGreen(prevGreen);
            context.setBlue(prevBlue);
            context.setAlpha(prevAlpha);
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

    public AzAutoGlowingLayer<K, T> withTexture(ResourceLocation texture) {
        return withTexture(context -> texture);
    }

    public AzAutoGlowingLayer<K, T> withTexture(Function<AzRendererPipelineContext<K, T>, ResourceLocation> provider) {
        this.textureProvider = provider;
        return this;
    }

    /**
     * Which quads to draw for the glow, by their UVs. The default keeps only quads whose UV area holds non-transparent
     * pixels in the glowmask, since the rest draw nothing.
     * <p>
     * This assumes the glow is drawn with the glowmask of the renderer's texture. If a subclass overrides
     * {@link #determineRenderType} it may draw with something else, so the default returns {@code null} (draw every
     * quad) for those; override this as well to restore culling with the right texture.
     *
     * @param context The current rendering context
     * @return the filter, or {@code null} to draw every quad
     */
    protected @Nullable AzQuadFilter glowFilter(AzRendererPipelineContext<K, T> context) {
        if (customRenderType || !usesGeneratedGlowTexture()) {
            return null;
        }

        ResourceLocation texture = this.activeGlowTexture == null
            ? getGlowTexture(context)
            : this.activeGlowTexture;
        return texture == null ? null : AzGlowCoverage.get(texture);
    }

    protected boolean usesGeneratedGlowTexture() {
        return this.textureProvider == null;
    }

    protected boolean hasTextureProvider() {
        return this.textureProvider != null;
    }

    protected @Nullable ResourceLocation getProvidedTexture(AzRendererPipelineContext<K, T> context) {
        return this.textureProvider == null ? null : this.textureProvider.apply(context);
    }

    private static boolean overridesDetermineRenderType(Class<?> type) {
        for (
            Class<?> current = type; current != null && current != AzAutoGlowingLayer.class; current = current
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

    /**
     * Calculates and returns the packed light value to be used in the rendering pipeline.
     *
     * @param context The rendering context that contains information about the current rendering pipeline, the
     *                animatable entity, and other rendering configurations.
     * @return The packed light value, typically used to determine the lighting conditions in rendering.
     */
    protected int getPackedLight(AzRendererPipelineContext<K, T> context) {
        return LightTexture.FULL_BRIGHT;
    }

    /**
     * Determines the appropriate RenderType for the animatable entity in the given rendering context. Handles special
     * cases such as invisibility, glowing appearance, and outline rendering.
     *
     * @param context The context containing the animatable and rendering configuration.
     * @return The appropriate RenderType for rendering the entity.
     */
    protected RenderType determineRenderType(AzRendererPipelineContext<K, T> context) {
        T animatable = context.animatable();
        ResourceLocation textureLocation = getGlowTexture(context);
        this.activeGlowTexture = textureLocation;

        if (textureLocation == null) {
            return null;
        }

        if (!(animatable instanceof Entity entity)) {
            return AutoGlowingTexture.getRenderTypeForTexture(textureLocation, false);
        }

        boolean isInvisible = entity.isInvisible();
        boolean appearsGlowing = Minecraft.getInstance().shouldEntityAppearGlowing(entity);
        boolean isPlayerInvisible = entity.isInvisibleTo(ClientUtils.getClientPlayer());

        if (isInvisible) {
            if (!isPlayerInvisible) {
                return RenderType.itemEntityTranslucentCull(textureLocation);
            }
            if (appearsGlowing) {
                return RenderType.outline(textureLocation);
            }
            return null;
        }

        if (appearsGlowing) {
            return AutoGlowingTexture.getRenderTypeForTexture(textureLocation, true);
        }

        return AutoGlowingTexture.getRenderTypeForTexture(textureLocation, false);
    }

    protected @Nullable ResourceLocation getGlowTexture(AzRendererPipelineContext<K, T> context) {
        if (hasTextureProvider()) {
            ResourceLocation texture = getProvidedTexture(context);

            if (texture != null) {
                AnimatableTexture.setAndUpdate(texture);
            }

            return texture;
        }

        ResourceLocation baseTexture = context.rendererPipeline()
            .config()
            .textureLocation(context.currentEntity(), context.animatable());
        return baseTexture == null ? null : AutoGlowingTexture.getEmissiveResource(baseTexture);
    }
}
