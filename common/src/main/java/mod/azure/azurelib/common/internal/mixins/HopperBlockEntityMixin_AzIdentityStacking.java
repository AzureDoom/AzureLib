package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.common.animation.cache.AzItemIdentity;

@Mixin(value = HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin_AzIdentityStacking {

    @Inject(method = "canMergeItems", at = @At("RETURN"), cancellable = true)
    private static void azurelib$ignoreIdentity(ItemStack a, ItemStack b, CallbackInfoReturnable<Boolean> cir) {
        if (
            !cir.getReturnValue() && a.getCount() <= a.getMaxStackSize() && AzItemIdentity.canStackIgnoringIdentity(
                a,
                b
            )
        ) {
            cir.setReturnValue(true);
        }
    }
}
