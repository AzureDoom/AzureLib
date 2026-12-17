package mod.azure.azurelib.render.entity;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings("unused")
public final class AzEntityRendererRegistry {

    private static final Map<EntityType<?>, EntityRendererProvider<?>> REPLACEMENTS =
        new ConcurrentHashMap<>();

    private AzEntityRendererRegistry() {}

    public static <T extends Entity> void replace(
        EntityType<? extends T> entityType,
        EntityRendererProvider<T> provider
    ) {
        Objects.requireNonNull(entityType);
        Objects.requireNonNull(provider);

        if (REPLACEMENTS.putIfAbsent(entityType, provider) != null) {
            throw new IllegalStateException(
                "A replacement renderer is already registered for " + entityType
            );
        }
    }

    public static Map<EntityType<?>, EntityRenderer<?, ?>> applyReplacements(
        Map<EntityType<?>, EntityRenderer<?, ?>> renderers,
        EntityRendererProvider.Context context
    ) {
        if (REPLACEMENTS.isEmpty()) {
            return renderers;
        }

        var result = new HashMap<>(renderers);

        REPLACEMENTS.forEach(
            (entityType, provider) -> result.put(entityType, provider.create(context))
        );

        return Map.copyOf(result);
    }
}
