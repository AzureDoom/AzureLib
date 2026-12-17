package mod.azure.azurelib.render;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import mod.azure.azurelib.animation.AzAnimator;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.layer.AzRenderLayer;

/**
 * The {@code AzRendererConfig} class is a configuration class used for defining rendering configurations for generic
 * animatable objects. It allows customization of model and texture locations, animators, render layers, and scale
 * factors.
 *
 * @param <K> The type of the key used to identify the animatable object. Typically, a UUID for items/entities and Long
 *            for BlockEntities.
 * @param <T> The type of animatable object this configuration applies to.
 */
@SuppressWarnings("unused")
public class AzRendererConfig<K, T> {

    private final Supplier<@Nullable AzAnimator<K, T>> animatorProvider;

    private final BiFunction<@Nullable Entity, T, Identifier> modelLocationProvider;

    private final BiFunction<AzRendererPipeline<K, T>, AzLayerRenderer<K, T>, AzModelRenderer<K, T>> modelRendererProvider;

    private final Function<AzRendererPipeline<K, T>, AzRendererPipelineContext<K, T>> pipelineContextFunction;

    private final BiFunction<@Nullable Entity, T, RenderType> renderTypeFunction;

    private final Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> preRenderEntry;

    private final Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> renderEntry;

    private final Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> postRenderEntry;

    private final List<AzRenderLayer<K, T>> renderLayers;

    private final BiFunction<@Nullable Entity, T, Identifier> textureLocationProvider;

    private final Function<T, Float> alphaFunction;

    private final Function<T, Float> scaleHeight;

    private final Function<T, Float> scaleWidth;

    private final BiFunction<@Nullable T, AzBone, @Nullable Identifier> boneTextureOverrideProvider;

    private final BiFunction<@Nullable T, AzBone, @Nullable RenderType> boneRenderTypeOverrideProvider;

    private @Nullable Predicate<RenderType> translucencySortFilter;

    public AzRendererConfig(
        Supplier<AzAnimator<K, T>> animatorProvider,
        BiFunction<@Nullable Entity, T, Identifier> modelLocationProvider,
        BiFunction<AzRendererPipeline<K, T>, AzLayerRenderer<K, T>, AzModelRenderer<K, T>> modelRendererProvider,
        Function<AzRendererPipeline<K, T>, AzRendererPipelineContext<K, T>> pipelineContextFunction,
        BiFunction<@Nullable Entity, T, RenderType> renderTypeFunction,
        List<AzRenderLayer<K, T>> renderLayers,
        Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> preRenderEntry,
        Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> renderEntry,
        Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> postRenderEntry,
        BiFunction<@Nullable Entity, T, Identifier> textureLocationProvider,
        Function<T, Float> alphaFunction,
        Function<T, Float> scaleHeight,
        Function<T, Float> scaleWidth,
        BiFunction<@Nullable T, AzBone, @Nullable Identifier> boneTextureOverrideProvider,
        BiFunction<@Nullable T, AzBone, @Nullable RenderType> boneRenderTypeOverrideProvider
    ) {
        this.animatorProvider = animatorProvider;
        this.modelLocationProvider = modelLocationProvider;
        this.modelRendererProvider = modelRendererProvider;
        this.pipelineContextFunction = pipelineContextFunction;
        this.renderTypeFunction = renderTypeFunction;
        this.renderLayers = Collections.unmodifiableList(renderLayers);
        this.preRenderEntry = preRenderEntry;
        this.renderEntry = renderEntry;
        this.postRenderEntry = postRenderEntry;
        this.textureLocationProvider = textureLocationProvider;
        this.alphaFunction = alphaFunction;
        this.scaleHeight = scaleHeight;
        this.scaleWidth = scaleWidth;
        this.boneTextureOverrideProvider = boneTextureOverrideProvider;
        this.boneRenderTypeOverrideProvider = boneRenderTypeOverrideProvider;
    }

    /**
     * Copies options that subclass builders don't pass through their constructors from the base config built by
     * {@link Builder#build()}. Subclass builders call this on the config they create.
     */
    protected void copyBaseOptions(AzRendererConfig<K, T> base) {
        this.translucencySortFilter = base.translucencySortFilter;
    }

    /**
     * @return which render types are sorted back to front across the model, its layers and bone overrides, or
     *         {@code null} if translucency sorting is off. See {@link AzTranslucencySorter}.
     */
    public @Nullable Predicate<RenderType> translucencySortFilter() {
        return translucencySortFilter;
    }

    public @Nullable AzAnimator<K, T> createAnimator() {
        return animatorProvider.get();
    }

    public Identifier modelLocation(T animatable) {
        return modelLocation(null, animatable);
    }

    public Identifier modelLocation(@Nullable Entity entity, T animatable) {
        return modelLocationProvider.apply(entity, animatable);
    }

    public AzRendererPipelineContext<K, T> pipelineContext(AzRendererPipeline<K, T> pipeline) {
        return pipelineContextFunction.apply(pipeline);
    }

    public Identifier textureLocation(T animatable) {
        return textureLocation(null, animatable);
    }

    public Identifier textureLocation(@Nullable Entity entity, T animatable) {
        return textureLocationProvider.apply(entity, animatable);
    }

    public AzModelRenderer<K, T> modelRendererProvider(
        AzRendererPipeline<K, T> pipeline,
        AzLayerRenderer<K, T> layerRenderer
    ) {
        return modelRendererProvider.apply(pipeline, layerRenderer);
    }

    public RenderType getRenderType(T animatable) {
        return getRenderType(null, animatable);
    }

    public RenderType getRenderType(@Nullable Entity entity, T animatable) {
        return renderTypeFunction.apply(entity, animatable);
    }

    public List<AzRenderLayer<K, T>> renderLayers() {
        return renderLayers;
    }

    public AzRendererPipelineContext<K, T> preRenderEntry(AzRendererPipelineContext<K, T> animatable) {
        return preRenderEntry.apply(animatable);
    }

    public AzRendererPipelineContext<K, T> renderEntry(AzRendererPipelineContext<K, T> animatable) {
        return renderEntry.apply(animatable);
    }

    public AzRendererPipelineContext<K, T> postRenderEntry(AzRendererPipelineContext<K, T> animatable) {
        return postRenderEntry.apply(animatable);
    }

    public float alpha(T entity) {
        return alphaFunction.apply(entity);
    }

    public float scaleHeight(T entity) {
        return scaleHeight.apply(entity);
    }

    public float scaleWidth(T entity) {
        return scaleWidth.apply(entity);
    }

    public @Nullable Identifier boneTextureOverrideProvider(AzBone bone) {
        return boneTextureOverrideProvider(null, bone);
    }

    public @Nullable Identifier boneTextureOverrideProvider(@Nullable T entity, AzBone bone) {
        return boneTextureOverrideProvider.apply(entity, bone);
    }

    public @Nullable RenderType boneRenderTypeOverrideProvider(AzBone bone) {
        return boneRenderTypeOverrideProvider(null, bone);
    }

    public @Nullable RenderType boneRenderTypeOverrideProvider(@Nullable T entity, AzBone bone) {
        return boneRenderTypeOverrideProvider.apply(entity, bone);
    }

    public static class Builder<K, T> {

        protected final BiFunction<@Nullable Entity, T, Identifier> modelLocationProvider;

        protected BiFunction<AzRendererPipeline<K, T>, AzLayerRenderer<K, T>, AzModelRenderer<K, T>> modelRendererProvider;

        protected Function<AzRendererPipeline<K, T>, AzRendererPipelineContext<K, T>> pipelineContextFunction;

        protected BiFunction<@Nullable Entity, T, RenderType> renderTypeProvider;

        public final List<AzRenderLayer<K, T>> renderLayers;

        protected Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> preRenderEntry;

        protected Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> renderEntry;

        protected Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> postRenderEntry;

        protected final BiFunction<@Nullable Entity, T, Identifier> textureLocationProvider;

        protected Supplier<@Nullable AzAnimator<K, T>> animatorProvider;

        protected Function<T, Float> alphaFunction;

        protected Function<T, Float> scaleHeight;

        protected Function<T, Float> scaleWidth;

        private BiFunction<@Nullable T, AzBone, @Nullable Identifier> boneTextureOverrideProvider;

        private BiFunction<@Nullable T, AzBone, @Nullable RenderType> boneRenderTypeOverrideProvider;

        private @Nullable Predicate<RenderType> translucencySortFilter;

        protected Builder(
            BiFunction<@Nullable Entity, T, Identifier> modelLocationProvider,
            BiFunction<@Nullable Entity, T, Identifier> textureLocationProvider
        ) {
            this.animatorProvider = () -> null;
            this.modelLocationProvider = modelLocationProvider;
            this.modelRendererProvider = AzModelRenderer::new;
            this.pipelineContextFunction = null;
            this.renderTypeProvider = (entity, animatable) -> RenderTypes.entityCutoutCull(
                textureLocationProvider.apply(entity, animatable)
            );
            this.renderLayers = new ObjectArrayList<>();
            this.preRenderEntry = $ -> $;
            this.renderEntry = $ -> $;
            this.postRenderEntry = $ -> $;
            this.textureLocationProvider = textureLocationProvider;
            this.alphaFunction = _ -> 1.0F;
            this.scaleHeight = _ -> 1.0F;
            this.scaleWidth = _ -> 1.0F;
            this.boneTextureOverrideProvider = (_, _) -> null;
            this.boneRenderTypeOverrideProvider = (_, _) -> null;
        }

        /**
         * Sorts all of the animatable's translucent geometry back to front together, across the model, its render
         * layers and bones with their own render type, instead of drawing each render type as its own batch. Fixes
         * translucent parts of one render type hiding translucent parts of another behind them. Off by default; when
         * the sorted geometry uses more than one render type it is submitted in runs over several submit orders. See
         * {@link AzTranslucencySorter} for the details and limits.
         *
         * @param enabled whether to sort the render types vanilla treats as translucent
         */
        public Builder<K, T> setTranslucencySorting(boolean enabled) {
            this.translucencySortFilter = enabled ? AzTranslucencySorter.DEFAULT_FILTER : null;
            return this;
        }

        /**
         * Like {@link #setTranslucencySorting(boolean)}, but with your own choice of which render types to sort, e.g.
         * to include a custom translucent render type that vanilla doesn't sort. Only quad-based render types can be
         * sorted.
         *
         * @param sortedRenderTypes which render types to sort, or {@code null} to turn sorting off
         */
        public Builder<K, T> setTranslucencySorting(@Nullable Predicate<RenderType> sortedRenderTypes) {
            this.translucencySortFilter = sortedRenderTypes == null
                ? null
                : sortedRenderTypes.and(renderType -> renderType.primitiveTopology() == PrimitiveTopology.QUADS);
            return this;
        }

        public Builder<K, T> setBoneTextureOverrideProvider(
            Function<AzBone, Identifier> boneTextureOverrideProvider
        ) {
            this.boneTextureOverrideProvider = (_, bone) -> boneTextureOverrideProvider.apply(bone);
            return this;
        }

        public Builder<K, T> setBoneTextureOverrideProvider(
            BiFunction<@Nullable T, AzBone, @Nullable Identifier> boneTextureOverrideProvider
        ) {
            this.boneTextureOverrideProvider = boneTextureOverrideProvider;
            return this;
        }

        public Builder<K, T> setBoneRenderTypeOverrideProvider(
            Function<AzBone, RenderType> boneRenderTypeOverrideProvider
        ) {
            this.boneRenderTypeOverrideProvider = (entity, bone) -> boneRenderTypeOverrideProvider.apply(bone);
            return this;
        }

        public Builder<K, T> setBoneRenderTypeOverrideProvider(
            BiFunction<@Nullable T, AzBone, @Nullable RenderType> boneRenderTypeOverrideProvider
        ) {
            this.boneRenderTypeOverrideProvider = boneRenderTypeOverrideProvider;
            return this;
        }

        public Builder<K, T> setModelRenderer(
            BiFunction<AzRendererPipeline<K, T>, AzLayerRenderer<K, T>, AzModelRenderer<K, T>> modelRendererProvider
        ) {
            this.modelRendererProvider = modelRendererProvider;
            return this;
        }

        public Builder<K, T> setPipelineContext(
            Function<AzRendererPipeline<K, T>, AzRendererPipelineContext<K, T>> pipelineContextFunction
        ) {
            this.pipelineContextFunction = pipelineContextFunction;
            return this;
        }

        public Builder<K, T> setPrerenderEntry(
            Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> preRenderEntry
        ) {
            this.preRenderEntry = preRenderEntry;
            return this;
        }

        public Builder<K, T> setRenderEntry(
            Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> renderEntry
        ) {
            this.renderEntry = renderEntry;
            return this;
        }

        public Builder<K, T> setPostRenderEntry(
            Function<AzRendererPipelineContext<K, T>, AzRendererPipelineContext<K, T>> postRenderEntry
        ) {
            this.postRenderEntry = postRenderEntry;
            return this;
        }

        /**
         * Sets the animator provider for the builder. The animator provider is responsible for supplying an instance of
         * {@link AzAnimator} that defines the animation logic for the target object.
         *
         * @param animatorProvider a {@link Supplier} that provides a {@link AzAnimator} instance or null if no custom
         *                         animation logic is required
         * @return the updated {@code Builder} instance for chaining configuration methods
         */
        public Builder<K, T> setAnimatorProvider(Supplier<@Nullable AzAnimator<K, T>> animatorProvider) {
            this.animatorProvider = animatorProvider;
            return this;
        }

        /**
         * Adds a {@link AzRenderLayer} to this config, to be called after the main model is rendered each frame
         */
        public Builder<K, T> addRenderLayer(AzRenderLayer<K, T> renderLayer) {
            this.renderLayers.add(renderLayer);
            return this;
        }

        /**
         * Sets the alpha value provider for the builder. The alpha value determines the opacity level of the rendered
         * object and is calculated dynamically based on the specified function.
         *
         * @param alphaFunction a {@link Function} that takes an object of type {@code T} and returns a {@code Float}
         *                      value representing the alpha (opacity) level, where 0.0 is fully transparent and 1.0 is
         *                      fully opaque
         * @return the updated {@code Builder} instance for chaining configuration methods
         */
        public Builder<K, T> setAlpha(Function<T, Float> alphaFunction) {
            this.alphaFunction = alphaFunction;
            return this;
        }

        /**
         * Sets the alpha transparency level for the builder, which determines the level of transparency to be applied.
         *
         * @param alpha the alpha transparency value to set, where 0.0 represents fully transparent and 1.0 represents
         *              fully opaque
         * @return the updated {@code Builder} instance for chaining configuration methods
         */
        public Builder<K, T> setAlpha(float alpha) {
            this.alphaFunction = $ -> alpha;
            return this;
        }

        /**
         * Sets the scaling factor uniformly for both width and height dimensions.
         *
         * @param scale the uniform scaling factor to be applied to both width and height
         * @return the {@code Builder} instance for method chaining
         */
        public Builder<K, T> setScale(float scale) {
            return setScale(scale, scale);
        }

        /**
         * Sets the scaling factors for both width and height.
         *
         * @param scaleWidth  the scaling factor for the width
         * @param scaleHeight the scaling factor for the height
         * @return the updated builder instance for chaining operations
         */
        public Builder<K, T> setScale(float scaleWidth, float scaleHeight) {
            this.scaleHeight = $ -> scaleHeight;
            this.scaleWidth = $ -> scaleWidth;
            return this;
        }

        /**
         * Sets the scaling function for both the width and height dimensions of the target object. The provided
         * function dynamically calculates scaling factors based on the input object of type {@code T}.
         *
         * @param scaleFunction a {@link Function} that takes an object of type {@code T} and returns a {@code Float}
         *                      value representing the scaling factor to be applied uniformly to both width and height
         * @return the updated {@code Builder} instance for chaining configuration methods
         */
        public Builder<K, T> setScale(Function<T, Float> scaleFunction) {
            this.scaleHeight = scaleFunction;
            this.scaleWidth = scaleFunction;
            return this;
        }

        /**
         * Sets the scaling functions for height and width dimensions. These functions dynamically calculate scaling
         * factors based on the input object of type {@code T}.
         *
         * @param scaleHeightFunction a {@link Function} that takes an object of type {@code T} and returns a
         *                            {@code Float} representing the scaling factor for the height dimension
         * @param scaleWidthFunction  a {@link Function} that takes an object of type {@code T} and returns a
         *                            {@code Float} representing the scaling factor for the width dimension
         * @return the updated {@code Builder} instance for chaining configuration methods
         */
        public Builder<K, T> setScale(Function<T, Float> scaleHeightFunction, Function<T, Float> scaleWidthFunction) {
            this.scaleHeight = scaleHeightFunction;
            this.scaleWidth = scaleWidthFunction;
            return this;
        }

        /**
         * Builds and returns a finalized {@link AzRendererConfig} instance with the current configuration settings
         * provided through the builder.
         *
         * @return a new instance of {@link AzRendererConfig} configured with the specified animator provider, model
         *         location provider, texture location provider, render layers, and scale factors.
         */
        public AzRendererConfig<K, T> build() {
            AzRendererConfig<K, T> config = new AzRendererConfig<>(
                animatorProvider,
                modelLocationProvider,
                modelRendererProvider,
                pipelineContextFunction,
                renderTypeProvider,
                renderLayers,
                preRenderEntry,
                renderEntry,
                postRenderEntry,
                textureLocationProvider,
                alphaFunction,
                scaleHeight,
                scaleWidth,
                boneTextureOverrideProvider,
                boneRenderTypeOverrideProvider
            );

            config.translucencySortFilter = translucencySortFilter;
            return config;
        }
    }
}
