package mod.azure.azurelib.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin_AzIdentityStacking {

    @WrapOperation(
        method = { "doClick", "moveItemStackTo" },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b, Operation<Boolean> original) {
        return original.call(a, b) || AzItemIdentity.canStackIgnoringIdentity(a, b);
    }

    @WrapOperation(
        method = "canItemQuickReplace",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private static boolean azurelib$stackingEqualsStatic(ItemStack a, ItemStack b, Operation<Boolean> original) {
        return original.call(a, b) || AzItemIdentity.canStackIgnoringIdentity(a, b);
    }

    @WrapOperation(
        method = "doClick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/Slot;setByPlayer(Lnet/minecraft/world/item/ItemStack;)V"
        )
    )
    private void azurelib$preserveDragDestination(
        Slot slot,
        ItemStack stack,
        Operation<Void> original,
        @Local(argsOnly = true) ContainerInput input
    ) {
        if (input == ContainerInput.QUICK_CRAFT) {
            AzItemIdentity.preserveMergeIdentity(slot.getItem(), stack);
        }

        original.call(slot, stack);
    }
}
