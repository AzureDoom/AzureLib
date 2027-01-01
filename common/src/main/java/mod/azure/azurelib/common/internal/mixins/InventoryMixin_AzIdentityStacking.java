package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.common.animation.cache.AzItemIdentity;

@Mixin(value = Inventory.class)
public abstract class InventoryMixin_AzIdentityStacking {

    @Redirect(
        method = "hasRemainingSpaceForItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }

    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"))
    private void azurelib$clearPickupRemainder(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || stack.isEmpty() || !AzItemIdentity.hasPersistentId(stack)) {
            return;
        }

        Inventory self = (Inventory) (Object) this;

        for (int i = 0; i < self.getContainerSize(); i++) {
            AzItemIdentity.clearDuplicateIdentity(stack, self.getItem(i));
        }
    }
}
