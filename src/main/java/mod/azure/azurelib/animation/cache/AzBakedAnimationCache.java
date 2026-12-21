package mod.azure.azurelib.animation.cache;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import mod.azure.azurelib.animation.molang.functions.AzMolangFunctions;
import mod.azure.azurelib.animation.primitive.AzBakedAnimation;
import mod.azure.azurelib.animation.primitive.AzBakedAnimations;
import mod.azure.azurelib.cache.AzResourceCache;
import mod.azure.azurelib.core.molang.MolangParser;
import mod.azure.azurelib.loading.FileLoader;
import mod.azure.azurelib.resource.AzResourceManager;
import mod.azure.azurelib.util.ResourceLocation;

/**
 * AzBakedAnimationCache is a singleton cache to manage and store preloaded animation data of type
 * {@link AzBakedAnimations}. It is an extension of {@link AzResourceCache} and provides mechanisms for managing
 * animation resources in Minecraft modding. Aimed at efficient storage and retrieval, as well as background processing
 * of animation data. <br>
 * Features:
 * <ul>
 * <li>Supports asynchronous loading of animation resources from the in-memory {@code ResourceManager}.
 * <li>Caches animation data keyed by {@link ResourceLocation}.
 * <li>Provides access to the cached animations or null values for non-existent records.</li>
 * </ul>
 */
public class AzBakedAnimationCache extends AzResourceCache {

    private static final AzBakedAnimationCache INSTANCE = new AzBakedAnimationCache();

    public static AzBakedAnimationCache getInstance() {
        return INSTANCE;
    }

    private volatile Map<ResourceLocation, AzBakedAnimations> bakedAnimations = java.util.Collections.emptyMap();

    private AzBakedAnimationCache() {}

    public CompletableFuture<Map<ResourceLocation, AzBakedAnimations>> loadAnimations(
        Executor backgroundExecutor,
        AzResourceManager resourceManager
    ) {
        AzMolangFunctions.register();
        MolangParser.clearExpressionCache();

        return loadResources(
            backgroundExecutor,
            resourceManager,
            "animations",
            resource -> FileLoader.loadAzAnimationsFile(resource, resourceManager)
        );
    }

    public int size() {
        return bakedAnimations.size();
    }

    public void apply(Map<ResourceLocation, AzBakedAnimations> animations) {
        this.bakedAnimations = animations;
    }

    public @Nullable AzBakedAnimation findAnimation(
        List<ResourceLocation> locations,
        String name,
        Consumer<ResourceLocation> missingFile
    ) {
        mod.azure.azurelib.cache.AzureLibCache.ensureLoaded();
        Map<ResourceLocation, AzBakedAnimations> snapshot = bakedAnimations;

        for (ResourceLocation location : locations) {
            AzBakedAnimations animations = snapshot.get(location);

            if (animations == null) {
                missingFile.accept(location);
                continue;
            }

            AzBakedAnimation animation = animations.getAnimation(name);

            if (animation != null) {
                return animation;
            }
        }

        return null;
    }

    public @Nullable AzBakedAnimations getNullable(ResourceLocation resourceLocation) {
        mod.azure.azurelib.cache.AzureLibCache.ensureLoaded();
        return bakedAnimations.get(resourceLocation);
    }
}
