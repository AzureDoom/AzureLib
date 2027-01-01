package mod.azure.azurelib.mixins;

import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.animation.cache.AzItemIdentity;
import mod.azure.azurelib.util.AzureLibUtil;

@Mixin(value = ItemStack.class)
public abstract class ItemStackMixin_AzIdentityStacking {

    @Inject(method = "splitStack", at = @At("RETURN"))
    private void azurelib$clearSplitIdentity(int amount, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = AzureLibUtil.self(this);
        AzItemIdentity.clearDuplicateIdentity(self, cir.getReturnValue());
    }
}
