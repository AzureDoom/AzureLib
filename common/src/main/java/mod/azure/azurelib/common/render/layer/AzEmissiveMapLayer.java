package mod.azure.azurelib.common.render.layer;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;
import java.util.function.ToIntFunction;

import mod.azure.azurelib.common.cache.texture.EmissiveMapTexture;
import mod.azure.azurelib.common.render.AzRendererPipelineContext;
import mod.azure.azurelib.core.object.Color;

/**
 * Renders a grayscale emissive intensity map over the base texture. Black pixels produce no emission, white pixels
 * produce full emission, and intermediate grayscale values produce partial emission. Uses textures with the "_emissive"
 * suffix. Unlike AzAutoGlowingLayer, the original base texture is not modified.
 */
public class AzEmissiveMapLayer<K, T> extends AzAutoGlowingLayer<K, T> {

    public AzEmissiveMapLayer() {
        super();
    }

    public AzEmissiveMapLayer(Color glowColor) {
        super(glowColor);
    }

    public AzEmissiveMapLayer(
        @Nullable ToIntFunction<AzRendererPipelineContext<K, T>> glowColor
    ) {
        super(glowColor);
    }

    @Override
    protected boolean usesGeneratedGlowTexture() {
        return true;
    }

    @Override
    protected @Nullable ResourceLocation getGlowTexture(AzRendererPipelineContext<K, T> context) {
        ResourceLocation baseTexture = context.rendererPipeline()
            .config()
            .textureLocation(context.currentEntity(), context.animatable());

        if (baseTexture == null) {
            return null;
        }

        if (!hasTextureProvider()) {
            return EmissiveMapTexture.getEmissiveResource(baseTexture);
        }

        ResourceLocation map = getProvidedTexture(context);
        return map == null ? null : EmissiveMapTexture.getEmissiveResource(baseTexture, map);
    }

    @Override
    public AzEmissiveMapLayer<K, T> withTexture(ResourceLocation texture) {
        return withTexture(context -> texture);
    }

    @Override
    public AzEmissiveMapLayer<K, T> withTexture(Function<AzRendererPipelineContext<K, T>, ResourceLocation> provider) {
        super.withTexture(provider);
        return this;
    }
}
