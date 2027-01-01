package mod.azure.azurelib.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(Inventory.class)
public abstract class InventoryMixin_AzIdentityStacking {

    @WrapOperation(
        method = "hasRemainingSpaceForItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b, Operation<Boolean> original) {
        return original.call(a, b) || AzItemIdentity.canStackIgnoringIdentity(a, b);
    }

    @WrapMethod(method = "addResource(ILnet/minecraft/world/item/ItemStack;)I")
    private int azurelib$clearPartialPickupIdentity(int slot, ItemStack source, Operation<Integer> original) {
        Inventory self = (Inventory) (Object) this;
        boolean empty = self.getItem(slot).isEmpty();
        int count = source.getCount();
        int remaining = original.call(slot, source);

        if (empty && remaining > 0 && remaining < count) {
            AzItemIdentity.clearDuplicateIdentity(source, self.getItem(slot));
        }

        return remaining;
    }
}
