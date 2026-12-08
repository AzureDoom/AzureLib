package mod.azure.azurelib.cache.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public abstract class AzAbstractTexture extends AnimatableTexture {

    protected static final String APPENDIX = "_glowmask";

    private static final Set<Identifier> GENERATED = ConcurrentHashMap.newKeySet();

    /** Base texture to glowmask path. Glow layers ask for this every frame, and building the path allocates. */
    private static final Map<Identifier, Identifier> EMISSIVE_PATHS = new ConcurrentHashMap<>();

    protected AzAbstractTexture(
        Identifier location,
        NativeImage sheet,
        @Nullable AnimationMetadataSection animation,
        boolean interpolateAlpha
    ) {
        super(location, sheet, animation, interpolateAlpha);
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

        RenderSystem.getDevice()
            .createCommandEncoder()
            .writeToTexture(texture, image.getPixelBytes(), 0, 0, 0, 0, image.getWidth(), image.getHeight());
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
            updateFrame(cached);
            return cached;
        }

        Identifier path = appendToPath(baseResource, APPENDIX);

        generateTexture(
            path,
            textureManager -> {
                ensureAzureLibTexture(baseResource);
                textureManager.registerProvider(path, AutoGlowingTexture.provider(baseResource));
            }
        );

        EMISSIVE_PATHS.put(baseResource, path);
        updateFrame(path);
        return path;
    }

    public static RenderType getRenderTypeForTexture(Identifier texture, boolean outline) {
        return RenderTypes.entityTranslucent(texture, outline);
    }

    public static RenderType getRenderType(Identifier texture) {
        return getRenderTypeForTexture(getEmissiveResource(texture), false);
    }

    public static RenderType getOutlineRenderType(Identifier texture) {
        return getRenderTypeForTexture(getEmissiveResource(texture), true);
    }
}
