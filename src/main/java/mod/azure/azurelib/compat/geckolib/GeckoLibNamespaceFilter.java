package mod.azure.azurelib.compat.geckolib;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.platform.Services;

public final class GeckoLibNamespaceFilter {

    private static final String GECKOLIB_CACHE = "software.bernie.geckolib3.resource.GeckoLibCache";

    private GeckoLibNamespaceFilter() {}

    public static void install(Object listener) {
        if (listener == null || !GECKOLIB_CACHE.equals(listener.getClass().getName())) {
            return;
        }

        try {
            GeckoLibLoaderBridge.install(listener, azureLibOnlyNamespaces());
        } catch (ReflectiveOperationException | LinkageError e) {
            AzureLib.LOGGER.warn(
                "Could not exclude AzureLib mods from GeckoLib's resource loading",
                e
            );
        }
    }

    static Set<String> azureLibOnlyNamespaces() {
        Set<String> namespaces = new HashSet<>(
            Services.PLATFORM.getDependentMods(AzureLib.MOD_ID, false)
        );

        namespaces.removeAll(
            findTransitiveDependents()
        );

        namespaces.add(AzureLib.MOD_ID);

        return Collections.unmodifiableSet(namespaces);
    }

    private static Set<String> findTransitiveDependents() {
        Set<String> dependents = new HashSet<>(
            Services.PLATFORM.getDependentMods(GeckoLibArmorCompat.MOD_ID, true)
        );

        Set<String> visited = new HashSet<>();
        ArrayDeque<String> pending = new ArrayDeque<>();

        visited.add(GeckoLibArmorCompat.MOD_ID);
        visited.add(AzureLib.MOD_ID);
        pending.add(GeckoLibArmorCompat.MOD_ID);

        while (!pending.isEmpty()) {
            String current = pending.removeFirst();

            for (String dependent : Services.PLATFORM.getDependentMods(current, false)) {
                if (visited.add(dependent)) {
                    dependents.add(dependent);
                    pending.addLast(dependent);
                }
            }
        }

        return dependents;
    }
}
