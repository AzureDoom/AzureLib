package mod.azure.azurelib.common.platform.services;

import net.minecraft.core.component.DataComponentType;

import java.nio.file.Path;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public interface IPlatformHelper {

    String getPlatformName();

    boolean isDevelopmentEnvironment();

    boolean isModLoaded(String modId);

    Set<String> getDependentMods(String modId, boolean includeOptional);

    /** Checks direct superclasses and interfaces using a JVM package prefix ending in '/'. */
    boolean hasSupertypeInPackage(String modId, String packagePrefix);

    Path getGameDir();

    boolean isServerEnvironment();

    boolean isEnvironmentClient();

    <T> Supplier<DataComponentType<T>> registerDataComponent(
        String id,
        UnaryOperator<DataComponentType.Builder<T>> builder
    );
}
