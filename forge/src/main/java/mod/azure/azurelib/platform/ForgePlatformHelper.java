package mod.azure.azurelib.platform;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import mod.azure.azurelib.platform.services.IPlatformHelper;

public class ForgePlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Forge";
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
                var matches = includeOptional || dependency.isMandatory();

                if (matches && dependency.getModId().equals(modId)) {
                    dependents.add(mod.getModId());
                    break;
                }
            }
        }

        return dependents;
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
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
    public Path modsDir() {
        return FMLPaths.MODSDIR.get();
    }

    @Override
    public double getEntityInteractionRange(Player player) {
        return player.isCreative() ? 5.0D : 3.0D;
    }
}
