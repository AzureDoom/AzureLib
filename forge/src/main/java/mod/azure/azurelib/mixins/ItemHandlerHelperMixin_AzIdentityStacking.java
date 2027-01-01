package mod.azure.azurelib.mixins;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = ItemHandlerHelper.class, remap = false)
public abstract class ItemHandlerHelperMixin_AzIdentityStacking {

    @Inject(
        method = { "canItemStacksStack", "canItemStacksStackRelaxed" },
        at = @At("RETURN"),
        cancellable = true,
        remap = false
    )
    private static void azurelib$ignoreIdentity(ItemStack a, ItemStack b, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && AzItemIdentity.canStackIgnoringIdentity(a, b) && a.areCapsCompatible(b)) {
            cir.setReturnValue(true);
        }
    }
}
