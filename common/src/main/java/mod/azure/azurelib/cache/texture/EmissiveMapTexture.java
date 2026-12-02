package mod.azure.azurelib.cache.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import mod.azure.azurelib.AzureLib;

public class EmissiveMapTexture extends AzAbstractTexture {

    private static final String APPENDIX = "_emissive";

    private static final Map<Identifier, Map<Identifier, Identifier>> EMISSIVE_PATHS =
        new ConcurrentHashMap<>();

    @Nullable
    private NativeImage generatedImage;

    private NativeImage pendingSheet;

    private boolean animatedStorage;

    private final Identifier textureBase;

    private final Identifier emissiveMap;

    private final Identifier generatedLocation;

    public EmissiveMapTexture(
        Identifier textureBase,
        Identifier emissiveMap
    ) {
        this(textureBase, emissiveMap, emissiveMap);
    }

    public EmissiveMapTexture(
        Identifier textureBase,
        Identifier emissiveMap,
        Identifier generatedLocation
    ) {
        super(generatedLocation);
        this.textureBase = textureBase;
        this.emissiveMap = emissiveMap;
        this.generatedLocation = generatedLocation;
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
                manager.registerAndLoad(path, new EmissiveMapTexture(baseResource, emissiveMap, path));
            }
        );

        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(path);

        if (texture instanceof EmissiveMapTexture) {
            ((EmissiveMapTexture) texture).attachToAnimation();
        }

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

    Identifier generatedLocation() {
        return this.generatedLocation;
    }

    @Override
    public @NonNull TextureContents loadContents(@NonNull ResourceManager resourceManager) throws IOException {
        if (this.pendingSheet != null) {
            this.pendingSheet.close();
            this.pendingSheet = null;
        }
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
                    return emptyContents();
                }
                var metadata = base.metadata().getSection(TextureMetadataSection.TYPE).orElse(null);
                var animation = base.metadata().getSection(AnimationMetadataSection.TYPE).orElse(null);
                NativeImage sheet = createEmissiveImage(baseImage, maskImage);
                NativeImage upload = null;
                try {
                    if (animation != null) {
                        var size = animation.calculateFrameSize(sheet.getWidth(), sheet.getHeight());
                        int w = size.width(), h = size.height();
                        if (w > 0 && h > 0 && sheet.getWidth() % w == 0 && sheet.getHeight() % h == 0) {
                            int columns = sheet.getWidth() / w;
                            int count = columns * (sheet.getHeight() / h);
                            var frames = new ArrayList<Integer>();
                            animation.frames().ifPresent(list -> list.forEach(frame -> {
                                if (
                                    frame.index() >= 0 && frame.index() < count && frame.time()
                                        .orElse(animation.defaultFrameTime()) > 0
                                )
                                    frames.add(frame.index());
                            }));
                            if (animation.frames().isEmpty() && animation.defaultFrameTime() > 0) {
                                for (int i = 0; i < count; i++)
                                    frames.add(i);
                            }
                            if (frames.size() > 1) {
                                upload = new NativeImage(w, h, true);
                                int first = frames.getFirst();
                                sheet.copyRect(
                                    upload,
                                    first % columns * w,
                                    first / columns * h,
                                    0,
                                    0,
                                    w,
                                    h,
                                    false,
                                    false
                                );
                            }
                        }
                    }
                    if (upload == null) {
                        upload = new NativeImage(sheet.getWidth(), sheet.getHeight(), true);
                        upload.copyFrom(sheet);
                    }
                    this.pendingSheet = sheet;
                    return new TextureContents(upload, metadata);
                } catch (RuntimeException | Error e) {
                    sheet.close();
                    if (upload != null)
                        upload.close();
                    throw e;
                }
            }
        } catch (IOException exception) {
            return emptyContents();
        }
    }

    private TextureContents emptyContents() {
        return new TextureContents(new NativeImage(1, 1, true), null);
    }

    @Override
    public void apply(@NonNull TextureContents contents) {
        NativeImage sheet = this.pendingSheet;
        this.pendingSheet = null;
        if (this.generatedImage != null)
            this.generatedImage.close();
        this.generatedImage = sheet;
        this.animatedStorage = sheet != null && (contents.image().getWidth() != sheet.getWidth()
            || contents.image().getHeight() != sheet.getHeight());
        super.apply(contents);
        if (sheet == null)
            AzGlowCoverage.registerNothing(this.generatedLocation);
        else
            AzGlowCoverage.register(this.generatedLocation, sheet);
    }

    @Override
    public void close() {
        if (this.generatedImage != null)
            this.generatedImage.close();
        if (this.pendingSheet != null)
            this.pendingSheet.close();
        this.generatedImage = null;
        this.pendingSheet = null;
        AzGlowCoverage.unregister(this.generatedLocation);
        super.close();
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
                this.animatedStorage && animated.isAnimated() && this.generatedImage.getWidth() == animated.sheetWidth()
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
}
