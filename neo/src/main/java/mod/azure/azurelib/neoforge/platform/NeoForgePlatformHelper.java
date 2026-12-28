package mod.azure.azurelib.neoforge.platform;

import net.minecraft.core.component.DataComponentType;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.language.IModInfo;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import mod.azure.azurelib.common.platform.services.IPlatformHelper;
import mod.azure.azurelib.neoforge.NeoForgeAzureLibMod;

public class NeoForgePlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Forge";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public Set<String> getDependentMods(String modId, boolean includeOptional) {
        var dependents = new HashSet<String>();

        for (var mod : ModList.get().getMods()) {
            for (var dependency : mod.getDependencies()) {
                var type = dependency.getType();
                var matches = type == IModInfo.DependencyType.REQUIRED
                    || includeOptional && type == IModInfo.DependencyType.OPTIONAL;

                if (matches && dependency.getModId().equals(modId)) {
                    dependents.add(mod.getModId());
                    break;
                }
            }
        }

        return dependents;
    }

    @Override
    public boolean hasSupertypeInPackage(String modId, String packagePrefix) {
        // NeoForge shares scan data across all mod IDs in the same file.
        var file = ModList.get().getModFileById(modId).getFile();

        for (var type : file.getScanResult().getClasses()) {
            if (type.parent() != null && type.parent().getInternalName().startsWith(packagePrefix)) {
                return true;
            }

            for (var iface : type.interfaces()) {
                if (iface.getInternalName().startsWith(packagePrefix)) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public Path getGameDir() {
        return FMLLoader.getGamePath();
    }

    @Override
    public boolean isServerEnvironment() {
        return FMLEnvironment.dist.isDedicatedServer();
    }

    @Override
    public <T> Supplier<DataComponentType<T>> registerDataComponent(
        String id,
        UnaryOperator<DataComponentType.Builder<T>> builder
    ) {
        return NeoForgeAzureLibMod.DATA_COMPONENTS_REGISTER.registerComponentType(id, builder);
    }

    @Override
    public boolean isEnvironmentClient() {
        return FMLEnvironment.dist.isClient();
    }
}
