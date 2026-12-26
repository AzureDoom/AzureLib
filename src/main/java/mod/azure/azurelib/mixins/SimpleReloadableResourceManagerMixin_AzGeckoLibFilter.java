package mod.azure.azurelib.mixins;

import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.azurelib.compat.geckolib.GeckoLibNamespaceFilter;

@Mixin(SimpleReloadableResourceManager.class)
public abstract class SimpleReloadableResourceManagerMixin_AzGeckoLibFilter {

    @Inject(method = "registerReloadListener", at = @At("HEAD"))
    private void azurelib$filterGeckoLib(IResourceManagerReloadListener listener, CallbackInfo ci) {
        GeckoLibNamespaceFilter.install(listener);
    }
}
