package mod.azure.azurelib.fabric.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.common.platform.services.IPlatformHelper;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Set<String> getDependentMods(String modId, boolean includeOptional) {
        var dependents = new HashSet<String>();

        for (var mod : FabricLoader.getInstance().getAllMods()) {
            var metadata = mod.getMetadata();

            for (var dependency : metadata.getDependencies()) {
                var kind = dependency.getKind();
                var matches = kind == ModDependency.Kind.DEPENDS
                    || includeOptional && kind.isPositive();

                if (matches && dependency.getModId().equals(modId)) {
                    dependents.add(metadata.getId());
                    break;
                }
            }
        }

        return dependents;
    }

    @Override
    public Path getGameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public boolean isServerEnvironment() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
    }

    @Override
    public <T> Supplier<DataComponentType<T>> registerDataComponent(
        String id,
        UnaryOperator<DataComponentType.Builder<T>> builder
    ) {
        final DataComponentType<T> componentType = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            AzureLib.modResource(id).toString(),
            builder.apply(DataComponentType.builder()).build()
        );

        return () -> componentType;
    }

    @Override
    public boolean isEnvironmentClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }
}
