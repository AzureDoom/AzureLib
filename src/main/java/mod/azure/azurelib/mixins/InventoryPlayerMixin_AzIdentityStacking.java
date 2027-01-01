package mod.azure.azurelib.mixins;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = InventoryPlayer.class)
public abstract class InventoryPlayerMixin_AzIdentityStacking {

    @Redirect(
        method = "storeItemStack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;areItemStackTagsEqual(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"
        )
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }

    @Inject(method = "addItemStackToInventory", at = @At("RETURN"))
    private void azurelib$clearPickupRemainder(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || stack == null || stack.stackSize <= 0 || !AzItemIdentity.hasPersistentId(stack)) {
            return;
        }

        InventoryPlayer self = (InventoryPlayer) (Object) this;

        for (int i = 0; i < self.getSizeInventory(); i++) {
            AzItemIdentity.clearDuplicateIdentity(stack, self.getStackInSlot(i));
        }
    }
}
