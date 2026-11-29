package mod.azure.azurelib.common.cache.texture;

import com.mojang.blaze3d.pipeline.RenderCall;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import mod.azure.azurelib.AzureLib;

public class EmissiveMapTexture extends AzAbstractTexture {

    private static final String APPENDIX = "_emissive";

    private static final Map<ResourceLocation, Map<ResourceLocation, ResourceLocation>> EMISSIVE_PATHS =
        new ConcurrentHashMap<>();

    @Nullable
    private NativeImage generatedImage;

    private final ResourceLocation textureBase;

    private final ResourceLocation emissiveMap;

    private final ResourceLocation generatedLocation;

    public EmissiveMapTexture(
        ResourceLocation textureBase,
        ResourceLocation emissiveMap
    ) {
        this(textureBase, emissiveMap, emissiveMap);
    }

    public EmissiveMapTexture(
        ResourceLocation textureBase,
        ResourceLocation emissiveMap,
        ResourceLocation generatedLocation
    ) {
        super(generatedLocation);
        this.textureBase = textureBase;
        this.emissiveMap = emissiveMap;
        this.generatedLocation = generatedLocation;
    }

    public static ResourceLocation getEmissiveResource(ResourceLocation baseResource) {
        return getEmissiveResource(baseResource, appendToPath(baseResource, APPENDIX));
    }

    public static ResourceLocation getEmissiveResource(ResourceLocation baseResource, ResourceLocation emissiveMap) {
        ResourceLocation path = EMISSIVE_PATHS.computeIfAbsent(baseResource, base -> new ConcurrentHashMap<>())
            .computeIfAbsent(
                emissiveMap,
                map -> ResourceLocation.fromNamespaceAndPath(
                    "azurelib",
                    "generated/emissive/" + encodeLocation(baseResource) + "/" + encodeLocation(map) + ".png"
                )
            );

        generateTexture(
            path,
            manager -> {
                AnimatableTexture.ensureLoaded(baseResource);
                manager.register(path, new EmissiveMapTexture(baseResource, emissiveMap, path));
            }
        );

        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(path);

        if (texture instanceof EmissiveMapTexture) {
            ((EmissiveMapTexture) texture).attachToAnimation();
        }

        return path;
    }

    private static String encodeLocation(ResourceLocation location) {
        byte[] bytes = location.toString().getBytes(StandardCharsets.UTF_8);
        char[] encoded = new char[bytes.length * 2];
        String digits = "0123456789abcdef";

        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 255;
            encoded[i * 2] = digits.charAt(value >>> 4);
            encoded[i * 2 + 1] = digits.charAt(value & 15);
        }

        return new String(encoded);
    }

    ResourceLocation generatedLocation() {
        return this.generatedLocation;
    }

    @Override
    protected RenderCall loadTexture(ResourceManager resourceManager, Minecraft mc) throws IOException {
        try {
            Resource base = resourceManager.getResourceOrThrow(this.textureBase);
            Resource mask = resourceManager.getResourceOrThrow(this.emissiveMap);

            try (
                InputStream baseStream = base.open();
                InputStream maskStream = mask.open();
                NativeImage baseImage = NativeImage.read(baseStream);
                NativeImage maskImage = NativeImage.read(maskStream)
            ) {
                if (baseImage.getWidth() != maskImage.getWidth() || baseImage.getHeight() != maskImage.getHeight()) {
                    AzureLib.LOGGER.error("Invalid emissive map: {}", this.emissiveMap);
                    return emptyTexture();
                }

                TextureMetadataSection metadata = base.metadata()
                    .getSection(TextureMetadataSection.SERIALIZER)
                    .orElse(null);
                boolean blur = metadata != null && metadata.isBlur();
                boolean clamp = metadata != null && metadata.isClamp();
                NativeImage generated = createEmissiveImage(baseImage, maskImage);
                return () -> replaceImage(generated, blur, clamp);
            }
        } catch (IOException exception) {
            return emptyTexture();
        }
    }

    private RenderCall emptyTexture() {
        return () -> replaceImage(new NativeImage(1, 1, true), false, false);
    }

    private void replaceImage(NativeImage image, boolean blur, boolean clamp) {
        if (this.generatedImage != null) {
            this.generatedImage.close();
        }

        this.generatedImage = image;
        AzGlowCoverage.register(this.generatedLocation, image);
        TextureUtil.prepareImage(getId(), 0, image.getWidth(), image.getHeight());
        image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), blur, clamp, false, false);
    }

    @Override
    public void close() {
        Runnable cleanup = () -> {
            if (this.generatedImage != null) {
                this.generatedImage.close();
                this.generatedImage = null;
            }
            AzGlowCoverage.unregister(this.generatedLocation);
        };
        if (RenderSystem.isOnRenderThreadOrInit()) {
            cleanup.run();
        } else {
            RenderSystem.recordRenderCall(cleanup::run);
        }
    }

    private void attachToAnimation() {
        if (this.generatedImage == null) {
            return;
        }

        AbstractTexture originalTexture = Minecraft.getInstance()
            .getTextureManager()
            .getTexture(this.textureBase);

        if (originalTexture instanceof AnimatableTexture) {
            AnimatableTexture animated =
                (AnimatableTexture) originalTexture;

            if (
                animated.isAnimated() && this.generatedImage.getWidth() == animated.sheetWidth()
                    && this.generatedImage.getHeight() == animated.sheetHeight()
            ) {
                animated.setEmissiveMapTexture(
                    this,
                    this.generatedImage
                );
            }
        }
    }

    boolean isCurrentImage(NativeImage image) {
        return this.generatedImage == image
            && Minecraft.getInstance().getTextureManager().getTexture(this.generatedLocation) == this;
    }

    void registerAnimatedCoverage(
        NativeImage image,
        int frameWidth,
        int frameHeight
    ) {
        AzGlowCoverage.registerFrames(
            this.generatedLocation,
            image,
            frameWidth,
            frameHeight
        );
    }

    static NativeImage createEmissiveImage(
        NativeImage base,
        NativeImage mask
    ) {
        int width = base.getWidth();
        int height = base.getHeight();

        NativeImage result = new NativeImage(width, height, true);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int basePixel = base.getPixelRGBA(x, y);
                int maskPixel = mask.getPixelRGBA(x, y);

                int baseAlpha = (basePixel >>> 24) & 0xFF;
                int maskAlpha = (maskPixel >>> 24) & 0xFF;

                int intensity = getIntensity(maskPixel);

                int alpha = Math.round(
                    intensity
                        * (baseAlpha / 255F)
                        * (maskAlpha / 255F)
                );

                result.setPixelRGBA(
                    x,
                    y,
                    (alpha << 24) | (basePixel & 0x00FFFFFF)
                );
            }
        }

        return result;
    }

    private static int getIntensity(int pixel) {
        int red = pixel & 0xFF;
        int green = (pixel >>> 8) & 0xFF;
        int blue = (pixel >>> 16) & 0xFF;

        return (red * 54 + green * 183 + blue * 19 + 128) >> 8;
    }

    public static RenderType getRenderType(ResourceLocation texture) {
        return AzAbstractTexture.getRenderTypeForTexture(
            getEmissiveResource(texture),
            false
        );
    }

    public static RenderType getOutlineRenderType(
        ResourceLocation texture
    ) {
        return AzAbstractTexture.getRenderTypeForTexture(
            getEmissiveResource(texture),
            true
        );
    }
}
