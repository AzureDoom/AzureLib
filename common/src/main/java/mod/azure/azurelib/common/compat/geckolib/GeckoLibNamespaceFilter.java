package mod.azure.azurelib.common.compat.geckolib;

import org.jetbrains.annotations.ApiStatus;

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
        var namespaces = new HashSet<>(Services.PLATFORM.getDependentMods(AzureLib.MOD_ID, false));
        namespaces.removeAll(Services.PLATFORM.getDependentMods(GeckoLibArmorCompat.MOD_ID, true));
        // Mods can inherit GeckoLib types through a transitive dependency.
        namespaces.removeIf(modId -> Services.PLATFORM.hasSupertypeInPackage(modId, "software/bernie/geckolib/"));
        namespaces.add(AzureLib.MOD_ID);
        return Set.copyOf(namespaces);
    }

    private GeckoLibNamespaceFilter() { /* NO-OP */}
}
