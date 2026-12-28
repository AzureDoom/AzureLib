package mod.azure.azurelib.common.compat.geckolib;

import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.common.platform.Services;

@ApiStatus.Internal
public final class GeckoLibNamespaceFilter {

    private static final Set<String> EXCLUSIONS = findAzureLibOnlyNamespaces();

    public static Set<String> azureLibOnlyNamespaces() {
        return EXCLUSIONS;
    }

    private static Set<String> findAzureLibOnlyNamespaces() {
        var namespaces = new HashSet<>(
            Services.PLATFORM.getDependentMods(AzureLib.MOD_ID, false)
        );

        namespaces.removeAll(
            findTransitiveDependents()
        );

        namespaces.add(AzureLib.MOD_ID);

        return Set.copyOf(namespaces);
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

    private GeckoLibNamespaceFilter() {}
}
