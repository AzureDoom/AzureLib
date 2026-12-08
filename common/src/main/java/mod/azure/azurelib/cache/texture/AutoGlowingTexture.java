package mod.azure.azurelib.cache.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.Optional;

import mod.azure.azurelib.AzureLib;

/**
 * Texture object type responsible for AzureLib's emissive render textures
 */
public class AutoGlowingTexture extends AzAbstractTexture {

    protected final Identifier textureBase;

    protected final Identifier glowLayer;

    protected AutoGlowingTexture(
        Identifier textureBase,
        Identifier glowLayer,
        NativeImage mask,
        @Nullable AnimationMetadataSection animation
    ) {
        super(glowLayer, mask, animation, false);
        this.textureBase = textureBase;
        this.glowLayer = glowLayer;
    }

    public static TextureProvider<Contents, AutoGlowingTexture> provider(Identifier textureBase) {
        return new Provider(textureBase);
    }

    static void stripGlowPixels(
        ResourceManager resourceManager,
        Resource baseResource,
        Identifier textureBase,
        NativeImage baseImage
    ) {
        if (textureBase.getPath().lastIndexOf('.') < 0)
            return;

        try {
            NativeImage mask = createMask(
                resourceManager,
                baseResource,
                textureBase,
                appendToPath(textureBase, APPENDIX),
                baseImage,
                false
            );

            if (mask != null)
                mask.close();
        } catch (RuntimeException e) {
            AzureLib.LOGGER.warn("Failed to apply glowmask to base texture: {}", textureBase, e);
        }
    }

    static @Nullable NativeImage createMask(
        ResourceManager resourceManager,
        Resource baseResource,
        Identifier textureBase,
        Identifier glowLayer,
        NativeImage baseImage,
        boolean report
    ) {
        NativeImage glowImage = null;

        try {
            Optional<Resource> glowLayerResource = resourceManager.getResource(glowLayer);
            AzGlowingTextureMeta glowLayerMeta = null;

            if (glowLayerResource.isPresent()) {
                glowImage = readImage(glowLayerResource.get());

                if (baseImage.getWidth() != glowImage.getWidth() || baseImage.getHeight() != glowImage.getHeight()) {
                    if (report) {
                        AzureLib.LOGGER.error(
                            "Glowmask size mismatch with base texture. Base size: {}x{}, Glowmask size: {}x{}, Location: {}",
                            baseImage.getWidth(),
                            baseImage.getHeight(),
                            glowImage.getWidth(),
                            glowImage.getHeight(),
                            glowLayer
                        );
                    }

                    glowImage.close();
                    return null;
                }

                glowLayerMeta = AzGlowingTextureMeta.fromExistingImage(glowImage);
            } else {
                Optional<AzGlowingTextureMeta> meta = baseResource.metadata().getSection(AzGlowingTextureMeta.TYPE);

                if (meta.isPresent()) {
                    glowLayerMeta = meta.get();
                    glowImage = new NativeImage(baseImage.getWidth(), baseImage.getHeight(), true);
                }
            }

            if (glowLayerMeta != null) {
                glowLayerMeta.createImageMask(baseImage, glowImage);
            }
        } catch (IOException e) {
            if (report)
                AzureLib.LOGGER.warn("Resource failed to open for glowlayer meta: {}", glowLayer, e);
        } catch (RuntimeException e) {
            if (glowImage != null)
                glowImage.close();

            throw e;
        }

        if (glowImage == null && report) {
            String expectedGlowmask = textureBase.toString().replace(".png", "_glowmask.png");
            AzureLib.LOGGER.warn(
                "Missing glowmask texture. Base texture: {}, Expected glowmask: {}",
                textureBase,
                expectedGlowmask
            );
        }

        return glowImage;
    }

    private static final class Provider extends BaseProvider<AutoGlowingTexture> {

        private final Identifier textureBase;

        private Provider(Identifier textureBase) {
            this.textureBase = textureBase;
        }

        @Override
        public @NonNull Contents prepareState(
            @NonNull ResourceManager manager,
            @NonNull Identifier id
        ) throws IOException {
            Resource baseResource = manager.getResourceOrThrow(this.textureBase);
            AnimationMetadataSection animation = baseResource.metadata()
                .getSection(AnimationMetadataSection.TYPE)
                .orElse(null);

            try (NativeImage baseImage = readImage(baseResource)) {
                NativeImage mask = createMask(manager, baseResource, this.textureBase, id, baseImage, true);

                return new Contents(mask, mask == null ? null : animation);
            }
        }

        @Override
        public @NonNull Contents missingState() {
            return new Contents(null, null);
        }

        @Override
        public @NonNull AutoGlowingTexture createTexture(@NonNull Contents contents, @NonNull Identifier id) {
            NativeImage mask = contents.take();

            if (mask == null) {
                AzGlowCoverage.registerNothing(id);
                return new AutoGlowingTexture(this.textureBase, id, emptyImage(), null);
            }

            var texture = new AutoGlowingTexture(this.textureBase, id, mask, contents.animation());

            if (texture.isAnimated()) {
                AzGlowCoverage.registerFrames(id, mask, texture.frameWidth(), texture.frameHeight());
            } else {
                AzGlowCoverage.register(id, mask);
            }

            return texture;
        }
    }
}
