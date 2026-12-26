package mod.azure.azurelib.compat.geckolib;

import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import software.bernie.geckolib3.file.AnimationFile;
import software.bernie.geckolib3.file.AnimationFileLoader;
import software.bernie.geckolib3.file.GeoModelLoader;
import software.bernie.geckolib3.geo.render.built.GeoModel;
import software.bernie.shadowed.eliotlash.molang.MolangParser;

import java.lang.reflect.Field;
import java.util.Set;

final class GeckoLibLoaderBridge {

    private GeckoLibLoaderBridge() {}

    static void install(Object cache, Set<String> excluded) throws ReflectiveOperationException {
        replace(cache, "animationLoader", new FilteredAnimationLoader(excluded));
        replace(cache, "modelLoader", new FilteredModelLoader(excluded));
    }

    private static void replace(Object cache, String name, Object loader) throws ReflectiveOperationException {
        Field field = cache.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(cache, loader);
    }

    private static final class FilteredAnimationLoader extends AnimationFileLoader {

        private final Set<String> excluded;

        private FilteredAnimationLoader(Set<String> excluded) {
            this.excluded = excluded;
        }

        @Override
        public AnimationFile loadAllAnimations(
            MolangParser parser,
            ResourceLocation location,
            IResourceManager manager
        ) {
            return excluded.contains(location.getResourceDomain())
                ? null
                : super.loadAllAnimations(parser, location, manager);
        }
    }

    private static final class FilteredModelLoader extends GeoModelLoader {

        private final Set<String> excluded;

        private FilteredModelLoader(Set<String> excluded) {
            this.excluded = excluded;
        }

        @Override
        public GeoModel loadModel(IResourceManager resourceManager, ResourceLocation location) {
            return excluded.contains(location.getResourceDomain())
                ? null
                : super.loadModel(resourceManager, location);
        }
    }
}
