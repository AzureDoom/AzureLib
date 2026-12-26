package mod.azure.azurelib.common.compat.geckolib;

import org.jetbrains.annotations.ApiStatus;

import java.util.HashSet;
import java.util.Set;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.common.platform.Services;

@ApiStatus.Internal
public final class GeckoLibNamespaceFilter {

    public static Set<String> azureLibOnlyNamespaces() {
        var namespaces = new HashSet<>(Services.PLATFORM.getDependentMods(AzureLib.MOD_ID, false));
        namespaces.removeAll(Services.PLATFORM.getDependentMods(GeckoLibArmorCompat.MOD_ID, true));
        namespaces.add(AzureLib.MOD_ID);
        return namespaces;
    }

    private GeckoLibNamespaceFilter() { /* NO-OP */}
}
