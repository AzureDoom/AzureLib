package mod.azure.azurelib.mixins.compat;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import mod.azure.azurelib.compat.geckolib.GeckoLibNamespaceFilter;

@Pseudo
@Mixin(targets = "software.bernie.geckolib3.resource.GeckoLibCache", remap = false)
public abstract class GeckoLibCacheMixin {

    @Shadow
    @Final
    private static Set<String> excludedNamespaces;

    @Inject(method = "reload", at = @At("HEAD"), require = 0)
    private void azurelib$excludeAzureLibNamespaces(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        for (var namespace : GeckoLibNamespaceFilter.azureLibOnlyNamespaces()) {
            excludedNamespaces.add(namespace);
        }
    }

    @ModifyVariable(method = "loadResources", at = @At("HEAD"), argsOnly = true, require = 0)
    private static Function<ResourceLocation, Object> azurelib$skipExcludedNamespaces(
        Function<ResourceLocation, Object> loader
    ) {
        return resource -> excludedNamespaces.contains(resource.getNamespace()) ? null : loader.apply(resource);
    }
}
