package mod.azure.azurelib.cache.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import mod.azure.azurelib.AzureLib;

public class EmissiveMapTexture extends AzAbstractTexture {

    private static final String APPENDIX = "_emissive";

    private static final Map<Identifier, Map<Identifier, Identifier>> EMISSIVE_PATHS =
        new ConcurrentHashMap<>();

    private final Identifier textureBase;

    private final Identifier emissiveMap;

    protected EmissiveMapTexture(
        Identifier textureBase,
        Identifier emissiveMap,
        Identifier generatedLocation,
        NativeImage sheet,
        @Nullable AnimationMetadataSection animation
    ) {
        super(generatedLocation, sheet, animation, true);
        this.textureBase = textureBase;
        this.emissiveMap = emissiveMap;
    }

    public static TextureProvider<Contents, EmissiveMapTexture> provider(
        Identifier textureBase,
        Identifier emissiveMap
    ) {
        return new Provider(textureBase, emissiveMap);
    }

    public static Identifier getEmissiveResource(Identifier baseResource) {
        return getEmissiveResource(baseResource, appendToPath(baseResource, APPENDIX));
    }

    public static Identifier getEmissiveResource(Identifier baseResource, Identifier emissiveMap) {
        Identifier path = EMISSIVE_PATHS.computeIfAbsent(baseResource, base -> new ConcurrentHashMap<>())
            .computeIfAbsent(
                emissiveMap,
                map -> Identifier.fromNamespaceAndPath(
                    "azurelib",
                    "generated/emissive/" + encodeLocation(baseResource) + "/" + encodeLocation(map) + ".png"
                )
            );

        generateTexture(
            path,
            manager -> {
                AnimatableTexture.ensureLoaded(baseResource);
                manager.registerProvider(path, provider(baseResource, emissiveMap));
            }
        );

        updateFrame(path);

        return path;
    }

    private static String encodeLocation(Identifier location) {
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

    public Identifier textureBase() {
        return this.textureBase;
    }

    public Identifier emissiveMap() {
        return this.emissiveMap;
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
                int basePixel = base.getPixel(x, y);
                int maskPixel = mask.getPixel(x, y);

                int baseAlpha = (basePixel >>> 24) & 0xFF;
                int maskAlpha = (maskPixel >>> 24) & 0xFF;

                int intensity = getIntensity(maskPixel);

                int alpha = Math.round(
                    intensity
                        * (baseAlpha / 255F)
                        * (maskAlpha / 255F)
                );

                result.setPixel(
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

    public static RenderType getRenderType(Identifier texture) {
        return AzAbstractTexture.getRenderTypeForTexture(
            getEmissiveResource(texture),
            false
        );
    }

    public static RenderType getOutlineRenderType(
        Identifier texture
    ) {
        return AzAbstractTexture.getRenderTypeForTexture(
            getEmissiveResource(texture),
            true
        );
    }

    private static final class Provider extends BaseProvider<EmissiveMapTexture> {

        private final Identifier textureBase;

        private final Identifier emissiveMap;

        private Provider(Identifier textureBase, Identifier emissiveMap) {
            this.textureBase = textureBase;
            this.emissiveMap = emissiveMap;
        }

        @Override
        public @NonNull Contents prepareState(@NonNull ResourceManager manager, @NonNull Identifier id) {
            try {
                Resource base = manager.getResourceOrThrow(this.textureBase);
                Resource mask = manager.getResourceOrThrow(this.emissiveMap);
                AnimationMetadataSection animation = base.metadata()
                    .getSection(AnimationMetadataSection.TYPE)
                    .orElse(null);

                try (
                    NativeImage baseImage = readImage(base);
                    NativeImage maskImage = readImage(mask)
                ) {
                    if (
                        baseImage.getWidth() != maskImage.getWidth() || baseImage.getHeight() != maskImage
                            .getHeight()
                    ) {
                        AzureLib.LOGGER.error("Invalid emissive map: {}", this.emissiveMap);
                        return new Contents(null, null);
                    }

                    return new Contents(createEmissiveImage(baseImage, maskImage), animation);
                }
            } catch (IOException exception) {
                return new Contents(null, null);
            }
        }

        @Override
        public @NonNull Contents missingState() {
            return new Contents(null, null);
        }

        @Override
        public @NonNull EmissiveMapTexture createTexture(@NonNull Contents contents, @NonNull Identifier id) {
            NativeImage sheet = contents.take();

            if (sheet == null) {
                AzGlowCoverage.registerNothing(id);
                return new EmissiveMapTexture(this.textureBase, this.emissiveMap, id, emptyImage(), null);
            }

            var texture = new EmissiveMapTexture(this.textureBase, this.emissiveMap, id, sheet, contents.animation());

            if (texture.isAnimated()) {
                AzGlowCoverage.registerFrames(id, sheet, texture.frameWidth(), texture.frameHeight());
            } else {
                AzGlowCoverage.register(id, sheet);
            }

            return texture;
        }
    }
}
