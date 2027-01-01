package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.common.animation.cache.AzItemIdentity;

@Mixin(value = ItemStackHandler.class, remap = false)
public abstract class ItemStackHandlerMixin_AzIdentityStacking {

    @Redirect(
        method = "insertItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
            remap = false
        ),
        remap = false
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }

    @Inject(method = "insertItem", at = @At("RETURN"), remap = false)
    private void azurelib$clearInsertRemainder(
        int slot,
        ItemStack stack,
        boolean simulate,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!simulate && cir.getReturnValue() != stack && !cir.getReturnValue().isEmpty()) {
            ItemStackHandler self = (ItemStackHandler) (Object) this;
            AzItemIdentity.clearDuplicateIdentity(self.getStackInSlot(slot), cir.getReturnValue());
        }
    }

    @Inject(method = "extractItem", at = @At("RETURN"), remap = false)
    private void azurelib$clearExtractedIdentity(
        int slot,
        int amount,
        boolean simulate,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!simulate && !cir.getReturnValue().isEmpty()) {
            ItemStackHandler self = (ItemStackHandler) (Object) this;
            AzItemIdentity.clearDuplicateIdentity(self.getStackInSlot(slot), cir.getReturnValue());
        }
    }
}
