package mod.azure.azurelib.animation.cache;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import mod.azure.azurelib.animation.molang.functions.AzMolangFunctions;
import mod.azure.azurelib.animation.primitive.AzBakedAnimation;
import mod.azure.azurelib.animation.primitive.AzBakedAnimations;
import mod.azure.azurelib.cache.AzResourceCache;
import mod.azure.azurelib.core.molang.MolangParser;
import mod.azure.azurelib.loading.FileLoader;

/**
 * AzBakedAnimationCache is a singleton cache to manage and store preloaded animation data of type
 * {@link AzBakedAnimations}. It is an extension of {@link AzResourceCache} and provides mechanisms for managing
 * animation resources in Minecraft modding. Aimed at efficient storage and retrieval, as well as background processing
 * of animation data. <br>
 * Features:
 * <ul>
 * <li>Supports asynchronous loading of animation resources from the in-memory {@code ResourceManager}.
 * <li>Caches animation data keyed by {@link Identifier}.
 * <li>Replaces the whole cache atomically on reload, so readers never see a partially loaded map.</li>
 * <li>Provides access to the cached animations or null values for non-existent records.</li>
 * </ul>
 */
public class AzBakedAnimationCache extends AzResourceCache {

    private static final AzBakedAnimationCache INSTANCE = new AzBakedAnimationCache();

    public static AzBakedAnimationCache getInstance() {
        return INSTANCE;
    }

    private volatile Map<Identifier, AzBakedAnimations> bakedAnimations = Map.of();

    private AzBakedAnimationCache() {}

    public CompletableFuture<Map<Identifier, AzBakedAnimations>> loadAnimations(
        Executor backgroundExecutor,
        ResourceManager resourceManager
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

    public void apply(Map<Identifier, AzBakedAnimations> animations) {
        this.bakedAnimations = animations;
    }

    public @Nullable AzBakedAnimation findAnimation(
        List<Identifier> locations,
        String name,
        Consumer<Identifier> missingFile
    ) {
        var snapshot = bakedAnimations;

        for (var location : locations) {
            var animations = snapshot.get(location);

            if (animations == null) {
                missingFile.accept(location);
                continue;
            }

            var animation = animations.getAnimation(name);

            if (animation != null) {
                return animation;
            }
        }

        return null;
    }

    public @Nullable AzBakedAnimations getNullable(Identifier resourceLocation) {
        return bakedAnimations.get(resourceLocation);
    }
}
