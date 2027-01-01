package mod.azure.azurelib.mixins;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = Container.class)
public abstract class ContainerMixin_AzIdentityStacking {

    @Redirect(
        method = { "slotClick", "mergeItemStack" },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;areItemStackTagsEqual(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"
        )
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }

    @Redirect(
        method = "canAddItemToSlot",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;areItemStackTagsEqual(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"
        )
    )
    private static boolean azurelib$stackingEqualsStatic(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }

    @Unique
    private UUID azurelib$dragIdentity;

    @Unique
    private Map<Slot, ItemStack> azurelib$dragSlots;

    @Inject(method = "slotClick", at = @At("HEAD"))
    private void azurelib$captureDragIdentity(
        int slotId,
        int button,
        ClickType type,
        EntityPlayer player,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        Container self = (Container) (Object) this;
        azurelib$dragIdentity = type == ClickType.QUICK_CRAFT
            ? AzItemIdentity.peek(player.inventory.getItemStack())
            : null;
        azurelib$dragSlots = null;

        if (azurelib$dragIdentity != null) {
            azurelib$dragSlots = new IdentityHashMap<>();

            for (Object entry : self.inventorySlots) {
                Slot slot = (Slot) entry;
                azurelib$dragSlots.put(slot, slot.getStack());
            }
        }
    }

    @Inject(method = "slotClick", at = @At("RETURN"))
    private void azurelib$clearDragDuplicates(
        int slotId,
        int button,
        ClickType type,
        EntityPlayer player,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        UUID id = azurelib$dragIdentity;
        azurelib$dragIdentity = null;
        Map<Slot, ItemStack> previousSlots = azurelib$dragSlots;
        azurelib$dragSlots = null;

        if (id == null || !(type == ClickType.QUICK_CRAFT)) {
            return;
        }

        Container self = (Container) (Object) this;
        ItemStack retained = player.inventory.getItemStack();

        if (!id.equals(AzItemIdentity.peek(retained))) {
            retained = null;
        }

        for (Object entry : self.inventorySlots) {
            Slot slot = (Slot) entry;
            ItemStack candidate = slot.getStack();

            if (previousSlots != null && id.equals(AzItemIdentity.peek(candidate))) {
                ItemStack previous = previousSlots.get(slot);

                if (previous != candidate) {
                    AzItemIdentity.preserveMergeIdentity(previous, candidate);
                }
            }

            if (!id.equals(AzItemIdentity.peek(candidate))) {
                continue;
            }

            if (retained == null) {
                retained = candidate;
            } else {
                AzItemIdentity.clearDuplicateIdentity(retained, candidate);
            }
        }
    }
}
