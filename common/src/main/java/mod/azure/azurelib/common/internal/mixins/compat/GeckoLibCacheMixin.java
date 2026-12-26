package mod.azure.azurelib.common.internal.mixins.compat;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

import mod.azure.azurelib.common.compat.geckolib.GeckoLibNamespaceFilter;

@Mixin(targets = "software.bernie.geckolib.cache.GeckoLibCache", remap = false)
public abstract class GeckoLibCacheMixin {

    @Shadow
    @Final
    private static Set<String> EXCLUDED_NAMESPACES;

    @Inject(method = "reload", at = @At("HEAD"), require = 0)
    private static void azurelib$excludeAzureLibNamespaces(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        for (var namespace : GeckoLibNamespaceFilter.azureLibOnlyNamespaces()) {
            EXCLUDED_NAMESPACES.add(namespace);
        }
    }
}
