package mod.azure.azurelib.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.minecraft.world.entity.player.Player;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import mod.azure.azurelib.platform.services.IPlatformHelper;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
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
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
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
    public Path modsDir() {
        return FabricLoader.getInstance().getGameDir().resolve("mods");
    }

    @Override
    public double getEntityInteractionRange(Player player) {
        return player.isCreative() ? 5.0D : 3.0D;
    }
}
