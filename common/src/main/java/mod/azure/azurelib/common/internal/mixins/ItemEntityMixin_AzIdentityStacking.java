package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.common.animation.cache.AzItemIdentity;

@Mixin(value = ItemEntity.class)
public abstract class ItemEntityMixin_AzIdentityStacking {

    @Inject(method = "areMergable", at = @At("RETURN"), cancellable = true)
    private static void azurelib$ignoreIdentity(ItemStack a, ItemStack b, CallbackInfoReturnable<Boolean> cir) {
        if (
            !cir.getReturnValue() && (long) a.getCount() + b.getCount() <= b.getMaxStackSize()
                && AzItemIdentity.canStackIgnoringIdentity(a, b)
        ) {
            cir.setReturnValue(true);
        }
    }
}
