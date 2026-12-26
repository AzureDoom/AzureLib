package mod.azure.azurelib.platform;

import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.versioning.ArtifactVersion;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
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
        return Loader.isModLoaded(modId);
    }

    @Override
    public Set<String> getDependentMods(String modId, boolean includeOptional) {
        Set<String> dependents = new HashSet<>();

        for (ModContainer mod : Loader.instance().getModList()) {
            boolean matches = contains(mod.getRequirements(), modId)
                || includeOptional
                    && (contains(mod.getDependencies(), modId) || contains(mod.getDependants(), modId));

            if (matches) {
                dependents.add(mod.getModId());
            }
        }

        return dependents;
    }

    private static boolean contains(Collection<ArtifactVersion> versions, String modId) {
        for (ArtifactVersion version : versions) {
            if (modId.equals(version.getLabel())) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        Object deobf = Launch.blackboard.get("fml.deobfuscatedEnvironment");
        return deobf instanceof Boolean && (Boolean) deobf;
    }

    @Override
    public Path getGameDir() {
        File home = Launch.minecraftHome;
        return (home != null ? home : new File(".")).toPath();
    }

    @Override
    public boolean isServerEnvironment() {
        return FMLCommonHandler.instance().getSide().isServer();
    }

    @Override
    public Path modsDir() {
        return getGameDir().resolve("mods");
    }
}
