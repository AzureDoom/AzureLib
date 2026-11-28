package mod.azure.azurelib.cache.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * Base type for AzureLib's generated textures.
 * <p>
 * 26.2 replaced the old {@code AbstractTexture#load}/{@code RenderCall}-based upload path with
 * {@link ReloadableTexture#loadContents}, which returns the decoded image and lets the texture manager perform the GPU
 * upload on the render thread — see {@link AnimatableTexture} and {@link AutoGlowingTexture} for the subclasses that
 * implement it.
 */
public abstract class AzAbstractTexture extends ReloadableTexture {

    protected static final String APPENDIX = "_glowmask";

    private static final Set<Identifier> GENERATED = ConcurrentHashMap.newKeySet();

    /** Base texture to glowmask path. Glow layers ask for this every frame, and building the path allocates. */
    private static final Map<Identifier, Identifier> EMISSIVE_PATHS = new ConcurrentHashMap<>();

    private static final BiFunction<Identifier, Boolean, RenderType> GLOWING_RENDER_TYPE =
        Util.memoize((texture, isGlowing) -> {
            var state = RenderSetup.builder(
                RenderPipelines.ENTITY_TRANSLUCENT
            )
                .withTexture("Sampler0", texture)
                .useLightmap()
                .useOverlay()
                .sortOnUpload()
                .setOutline(
                    isGlowing
                        ? RenderSetup.OutlineProperty.AFFECTS_OUTLINE
                        : RenderSetup.OutlineProperty.NONE
                )
                .createRenderSetup();

            return RenderType.create("az_glowing_layer", state);
        });

    public AzAbstractTexture(Identifier location) {
        super(location);
    }

    public static void onRenderThread(Runnable renderCall) {
        if (RenderSystem.isOnRenderThread()) {
            renderCall.run();
        } else {
            RenderSystem.queueFencedTask(renderCall);
        }
    }

    protected static void generateTexture(
        Identifier texturePath,
        Consumer<TextureManager> textureManagerConsumer
    ) {
        if (!RenderSystem.isOnRenderThread())
            throw new IllegalThreadStateException(
                "Texture loading called outside of the render thread! This should DEFINITELY not be happening."
            );

        if (!GENERATED.add(texturePath))
            return;

        try {
            textureManagerConsumer.accept(Minecraft.getInstance().getTextureManager());
        } catch (RuntimeException | Error e) {
            GENERATED.remove(texturePath);
            throw e;
        }
    }

    /** Upload a NativeImage into an existing GPU texture. */
    public static void uploadSimple(GpuTexture texture, NativeImage image) {
        if (texture == null || texture.isClosed())
            return;

        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image);
    }

    public static Identifier appendToPath(Identifier location, String suffix) {
        String path = location.getPath();
        int i = path.lastIndexOf('.');

        return Identifier.fromNamespaceAndPath(
            location.getNamespace(),
            path.substring(0, i) + suffix + path.substring(i)
        );
    }

    public static Identifier getEmissiveResource(Identifier baseResource) {
        var cached = EMISSIVE_PATHS.get(baseResource);

        if (cached != null) {
            return cached;
        }

        Identifier path = appendToPath(baseResource, APPENDIX);

        generateTexture(
            path,
            textureManager -> textureManager.registerAndLoad(path, new AutoGlowingTexture(baseResource, path))
        );

        EMISSIVE_PATHS.put(baseResource, path);
        return path;
    }

    public static RenderType getRenderTypeForTexture(Identifier texture, boolean outline) {
        return GLOWING_RENDER_TYPE.apply(texture, outline);
    }

    public static RenderType getRenderType(Identifier texture) {
        return GLOWING_RENDER_TYPE.apply(
            getEmissiveResource(texture),
            false
        );
    }

    public static RenderType getOutlineRenderType(Identifier texture) {
        return GLOWING_RENDER_TYPE.apply(
            getEmissiveResource(texture),
            true
        );
    }
}
