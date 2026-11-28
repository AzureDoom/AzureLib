package mod.azure.azurelib.cache.texture;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.render.vertex.RenderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.TextureMetadataSection;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EmissiveMapTexture extends GeoAbstractTexture {

    private static final String APPENDIX = "_emissive";

    private static final Map<ResourceLocation, Map<ResourceLocation, ResourceLocation>> EMISSIVE_PATHS = new ConcurrentHashMap<>();

    @Nullable
    private BufferedImage generatedImage;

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
        this.textureBase = textureBase;
        this.emissiveMap = emissiveMap;
        this.generatedLocation = generatedLocation;
    }

    public static ResourceLocation getEmissiveResource(ResourceLocation baseResource) {
        return getEmissiveResource(baseResource, appendToPath(baseResource, APPENDIX));
    }

    public static ResourceLocation getEmissiveResource(ResourceLocation baseResource, ResourceLocation emissiveMap) {
        ResourceLocation path = EMISSIVE_PATHS.computeIfAbsent(baseResource, base -> new ConcurrentHashMap<>())
                .computeIfAbsent(emissiveMap, map -> new ResourceLocation(
                        "azurelib",
                        "generated/emissive/" + encodeLocation(baseResource) + "/" + encodeLocation(map) + ".png"
                ));

        AnimatableTexture.ensureLoaded(baseResource);

        net.minecraft.client.renderer.texture.TextureManager manager = Minecraft.getMinecraft().getTextureManager();
        if (manager.getTexture(path) == null) {
            manager.loadTexture(path, new EmissiveMapTexture(baseResource, emissiveMap, path));
        }

        ITextureObject texture = Minecraft.getMinecraft().getTextureManager().getTexture(path);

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

    @Nullable
    @Override
    protected Runnable loadTexture(IResourceManager resourceManager, Minecraft mc) throws IOException {
        this.deleteGlTexture();
        BufferedImage baseImage;
        BufferedImage emissiveImage;
        this.generatedImage = null;
        AzGlowCoverage.unregister(this.generatedLocation);

        boolean blur = false;
        boolean clamp = false;

        try {
            IResource resource = resourceManager.getResource(this.textureBase);
            try (InputStream stream = resource.getInputStream()) {

                baseImage = ImageIO.read(stream);

                if (resource.hasMetadata()) {
                    TextureMetadataSection metadata =
                            (TextureMetadataSection) resource.getMetadata("texture");

                    if (metadata != null) {
                        blur = metadata.getTextureBlur();
                        clamp = metadata.getTextureClamp();
                    }
                }
            }
        } catch (IOException exception) {
            return emptyTexture();
        }

        try (InputStream stream = resourceManager.getResource(this.emissiveMap).getInputStream()) {
            emissiveImage = ImageIO.read(stream);
        } catch (IOException exception) {
            return emptyTexture();
        }

        if (
                baseImage == null ||
                        emissiveImage == null ||
                        baseImage.getWidth() != emissiveImage.getWidth() ||
                        baseImage.getHeight() != emissiveImage.getHeight()
        ) {
            AzureLib.LOGGER.error(
                    "Invalid emissive map: {}",
                    this.emissiveMap
            );
            return emptyTexture();
        }

        BufferedImage generated = createEmissiveImage(
                baseImage,
                emissiveImage
        );

        this.generatedImage = generated;

        AzGlowCoverage.register(
                this.generatedLocation,
                generated
        );

        TextureUtil.uploadTextureImageAllocate(getGlTextureId(), generated, blur, clamp);
        final boolean finalBlur = blur;
        final boolean finalClamp = clamp;

        return () -> uploadSimple(
                getGlTextureId(),
                generated,
                finalBlur,
                finalClamp
        );
    }

    private Runnable emptyTexture() {
        this.generatedImage = null;

        BufferedImage empty = new BufferedImage(
                1,
                1,
                BufferedImage.TYPE_INT_ARGB
        );

        AzGlowCoverage.register(this.generatedLocation, empty);

        return () -> uploadSimple(
                getGlTextureId(),
                empty,
                false,
                false
        );
    }

    private void attachToAnimation() {
        if (this.generatedImage == null) {
            return;
        }

        ITextureObject originalTexture = Minecraft.getMinecraft()
                .getTextureManager()
                .getTexture(this.textureBase);

        if (originalTexture instanceof AnimatableTexture) {
            AnimatableTexture animated =
                    (AnimatableTexture) originalTexture;

            if (animated.isAnimated()) {
                animated.setEmissiveMapTexture(
                        this,
                        this.generatedImage
                );
            }
        }
    }

    boolean isCurrentImage(BufferedImage image) {
        return this.generatedImage == image
                && Minecraft.getMinecraft().getTextureManager().getTexture(this.generatedLocation) == this;
    }

    void registerAnimatedCoverage(
            BufferedImage image,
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

    static BufferedImage createEmissiveImage(
            BufferedImage base,
            BufferedImage mask
    ) {
        int width = base.getWidth();
        int height = base.getHeight();

        BufferedImage result = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_INT_ARGB
        );

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int basePixel = base.getRGB(x, y);
                int maskPixel = mask.getRGB(x, y);

                int baseAlpha = (basePixel >>> 24) & 0xFF;
                int maskAlpha = (maskPixel >>> 24) & 0xFF;

                int intensity = getIntensity(maskPixel);

                int alpha = Math.round(
                        intensity
                                * (baseAlpha / 255F)
                                * (maskAlpha / 255F)
                );

                result.setRGB(
                        x,
                        y,
                        (alpha << 24) | (basePixel & 0x00FFFFFF)
                );
            }
        }

        return result;
    }

    private static int getIntensity(int pixel) {
        int red = (pixel >>> 16) & 0xFF;
        int green = (pixel >>> 8) & 0xFF;
        int blue = pixel & 0xFF;

        return (red * 54 + green * 183 + blue * 19 + 128) >> 8;
    }

    public static RenderType getRenderType(ResourceLocation texture) {
        return RenderType.emissive(
                getEmissiveResource(texture),
                false
        );
    }

    public static RenderType getOutlineRenderType(
            ResourceLocation texture
    ) {
        return RenderType.emissive(
                getEmissiveResource(texture),
                true
        );
    }
}
