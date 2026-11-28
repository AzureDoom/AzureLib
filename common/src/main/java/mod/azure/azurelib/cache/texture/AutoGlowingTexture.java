/**
 * This class is a fork of the matching class found in the Geckolib repository. Original source:
 * https://github.com/bernie-g/geckolib Copyright © 2024 Bernie-G. Licensed under the MIT License.
 * https://github.com/bernie-g/geckolib/blob/main/LICENSE
 */
package mod.azure.azurelib.cache.texture;

import com.mojang.blaze3d.pipeline.RenderCall;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.function.BiFunction;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.platform.Services;
import mod.azure.azurelib.resource.GeoGlowingTextureMeta;

/**
 * Texture object type responsible for AzureLib's emissive render textures
 */
public class AutoGlowingTexture extends GeoAbstractTexture {

    private static final RenderStateShard.ShaderStateShard SHADER_STATE = new RenderStateShard.ShaderStateShard(
        GameRenderer::getRendertypeEyesShader
    );

    private static final RenderStateShard.TransparencyStateShard TRANSPARENCY_STATE =
        new RenderStateShard.TransparencyStateShard("translucent_transparency", () -> {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA
            );
        }, () -> {
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        });

    private static final RenderStateShard.WriteMaskStateShard WRITE_MASK = new RenderStateShard.WriteMaskStateShard(
        true,
        true
    );

    protected static final BiFunction<ResourceLocation, Boolean, RenderType> GLOWING_RENDER_TYPE = Util.memoize(
        (texture, isGlowing) -> {
            RenderStateShard.TextureStateShard textureState = new RenderStateShard.TextureStateShard(
                texture,
                false,
                false
            );

            return RenderType.create(
                "az_glowing_layer",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                    .setShaderState(SHADER_STATE)
                    .setTextureState(textureState)
                    .setTransparencyState(TRANSPARENCY_STATE)
                    .setLightmapState(RenderStateShard.LIGHTMAP)
                    .setOverlayState(new RenderStateShard.OverlayStateShard(true))
                    .setWriteMaskState(WRITE_MASK)
                    .createCompositeState(isGlowing)
            );
        }
    );

    private static final String APPENDIX = "_glowmask";

    /** Base texture to glowmask path. */
    private static final Map<ResourceLocation, ResourceLocation> EMISSIVE_PATHS = new ConcurrentHashMap<>();

    protected final ResourceLocation textureBase;

    protected final ResourceLocation glowLayer;

    public AutoGlowingTexture(ResourceLocation originalLocation, ResourceLocation location) {
        this.textureBase = originalLocation;
        this.glowLayer = location;
    }

    /**
     * Get the emissive resource equivalent of the input resource path.<br>
     * Additionally, prepares the texture manager for the missing texture if the resource is not present
     *
     * @return The glowlayer resource path for the provided input path
     */
    public static ResourceLocation getEmissiveResource(ResourceLocation baseResource) {
        ResourceLocation path = EMISSIVE_PATHS.computeIfAbsent(baseResource, base -> appendToPath(base, APPENDIX));

        generateTexture(
            path,
            textureManager -> textureManager.register(path, new AutoGlowingTexture(baseResource, path))
        );

        return path;
    }

    /**
     * Generates the glow layer {@link NativeImage} and appropriately modifies the base texture for use in glow render
     * layers
     */
    @Nullable
    @Override
    protected RenderCall loadTexture(ResourceManager resourceManager, Minecraft mc) throws IOException {
        AbstractTexture originalTexture;

        try {
            originalTexture = mc.submit(() -> {
                var tm = mc.getTextureManager();
                var tex = tm.getTexture(this.textureBase);

                if (!(tex instanceof AnimatableTexture)) {
                    boolean hasAnimationMetadata = false;

                    try {
                        var resource = resourceManager.getResourceOrThrow(this.textureBase);

                        hasAnimationMetadata =
                            resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).isPresent();
                    } catch (IOException ignored) {}

                    if (hasAnimationMetadata) {
                        var ours = new AnimatableTexture(this.textureBase);
                        tm.register(this.textureBase, ours);
                        tex = ours;
                    }
                }

                return tex;
            }).get();
        } catch (InterruptedException | ExecutionException e) {
            throw new IOException(
                "Failed to load original texture: " + this.textureBase,
                e
            );
        }

        Resource textureBaseResource = resourceManager.getResourceOrThrow(this.textureBase);
        NativeImage baseImage = originalTexture instanceof DynamicTexture dynamicTexture
            ? dynamicTexture.getPixels()
            : NativeImage.read(textureBaseResource.open());
        NativeImage glowImage = null;
        TextureMetadataSection textureBaseMeta = textureBaseResource.metadata()
            .getSection(TextureMetadataSection.SERIALIZER)
            .orElse(null);
        boolean blur = textureBaseMeta != null && textureBaseMeta.isBlur();
        boolean clamp = textureBaseMeta != null && textureBaseMeta.isClamp();

        try {
            Resource glowLayerResource = resourceManager.getResource(this.glowLayer).orElse(null);
            GeoGlowingTextureMeta glowLayerMeta = null;

            if (glowLayerResource != null) {
                glowImage = NativeImage.read(glowLayerResource.open());

                if (baseImage.getWidth() != glowImage.getWidth() || baseImage.getHeight() != glowImage.getHeight()) {
                    AzureLib.LOGGER.error(
                        "Glowmask size mismatch with base texture. Base size: {}x{}, Glowmask size: {}x{}, Location: {}",
                        baseImage.getWidth(),
                        baseImage.getHeight(),
                        glowImage.getWidth(),
                        glowImage.getHeight(),
                        this.glowLayer
                    );
                    glowImage.close();
                    if (!(originalTexture instanceof DynamicTexture)) {
                        baseImage.close();
                    }
                    AzGlowCoverage.unregister(this.glowLayer);
                    return null;
                }

                glowLayerMeta = GeoGlowingTextureMeta.fromExistingImage(glowImage);
            } else {
                GeoGlowingTextureMeta meta = textureBaseResource.metadata()
                    .getSection(GeoGlowingTextureMeta.DESERIALIZER)
                    .orElse(null);

                if (meta != null) {
                    glowLayerMeta = meta;
                    glowImage = new NativeImage(baseImage.getWidth(), baseImage.getHeight(), true);
                }
            }

            if (glowLayerMeta != null) {
                glowLayerMeta.createImageMask(baseImage, glowImage);

                if (Services.PLATFORM.isDevelopmentEnvironment()) {
                    printDebugImageToDisk(this.textureBase, baseImage);
                    printDebugImageToDisk(this.glowLayer, glowImage);
                }
            }
        } catch (IOException e) {
            AzureLib.LOGGER.warn("Resource failed to open for glowlayer meta: {}", this.glowLayer, e);
        }

        NativeImage mask = glowImage;

        if (mask == null) {
            String expectedGlowmask = this.textureBase.toString().replace(".png", "_glowmask.png");
            AzureLib.LOGGER.warn(
                "Missing glowmask texture. Base texture: {}, Expected glowmask: {}",
                this.textureBase,
                expectedGlowmask
            );
            if (!(originalTexture instanceof DynamicTexture)) {
                baseImage.close();
            }
            AzGlowCoverage.unregister(this.glowLayer);
            return null;
        }

        boolean animated = originalTexture instanceof AnimatableTexture animatableTexture && animatableTexture
            .isAnimated();

        if (animated) {
            var frameSize = ((AnimatableTexture) originalTexture).animationContents.frameSize;
            AzGlowCoverage.registerFrames(this.glowLayer, mask, frameSize.width(), frameSize.height());
        } else {
            AzGlowCoverage.register(this.glowLayer, mask);
        }

        return () -> {
            if (animated) {
                ((AnimatableTexture) originalTexture).animationContents.animatedTexture.setGlowMaskTexture(
                    this,
                    baseImage,
                    mask
                );
                baseImage.close();
                return;
            }

            uploadSimple(getId(), mask, blur, clamp);

            if (originalTexture instanceof DynamicTexture dynamicTexture) {
                dynamicTexture.upload();
            } else {
                uploadSimple(originalTexture.getId(), baseImage, blur, clamp);
            }
        };
    }

    public static RenderType getRenderTypeForTexture(ResourceLocation texture, boolean outline) {
        return GLOWING_RENDER_TYPE.apply(texture, outline);
    }

    /**
     * Return a cached instance of the RenderType for the given texture for GeoGlowingLayer rendering.
     *
     * @param texture The texture of the resource to apply a glow layer to
     */
    public static RenderType getRenderType(ResourceLocation texture) {
        return GLOWING_RENDER_TYPE.apply(getEmissiveResource(texture), false);
    }

    /**
     * Return a cached instance of the RenderType for the given texture for AutoGlowingGeoLayer rendering, while the
     * entity has an outline
     *
     * @param texture The texture of the resource to apply a glow layer to
     */
    public static RenderType getOutlineRenderType(ResourceLocation texture) {
        return GLOWING_RENDER_TYPE.apply(getEmissiveResource(texture), true);
    }
}
