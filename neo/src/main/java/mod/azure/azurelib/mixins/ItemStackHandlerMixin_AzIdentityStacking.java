package mod.azure.azurelib.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = ItemStackHandler.class, remap = false)
public abstract class ItemStackHandlerMixin_AzIdentityStacking {

    @WrapOperation(
        method = "insertItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
            remap = false
        ),
        remap = false
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b, Operation<Boolean> original) {
        return original.call(a, b) || AzItemIdentity.canStackIgnoringIdentity(a, b);
    }

    @Inject(method = "insertItem", at = @At("RETURN"), remap = false)
    private void azurelib$clearInsertRemainder(
        int slot,
        ItemStack stack,
        boolean simulate,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        ItemStack remainder = cir.getReturnValue();

        if (!simulate && remainder != stack && !remainder.isEmpty()) {
            ItemStackHandler self = (ItemStackHandler) (Object) this;
            AzItemIdentity.clearDuplicateIdentity(self.getStackInSlot(slot), remainder);
        }
    }

    @Inject(method = "extractItem", at = @At("RETURN"), remap = false)
    private void azurelib$clearExtractedIdentity(
        int slot,
        int amount,
        boolean simulate,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        ItemStack extracted = cir.getReturnValue();

        if (!simulate && !extracted.isEmpty()) {
            ItemStackHandler self = (ItemStackHandler) (Object) this;
            AzItemIdentity.clearDuplicateIdentity(self.getStackInSlot(slot), extracted);
        }
    }
}
