package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.common.animation.cache.AzItemIdentity;

@Mixin(value = ItemStack.class)
public abstract class ItemStackMixin_AzIdentityStacking {

    @Inject(method = "split", at = @At("RETURN"))
    private void azurelib$clearSplitIdentity(int amount, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        AzItemIdentity.clearDuplicateIdentity(self, cir.getReturnValue());
    }
}
