package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

import mod.azure.azurelib.common.animation.cache.AzItemIdentity;

@Mixin(value = AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin_AzIdentityStacking {

    @Redirect(
        method = { "doClick", "moveItemStackTo" },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private boolean azurelib$stackingEquals(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }

    @Redirect(
        method = "canItemQuickReplace",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private static boolean azurelib$stackingEqualsStatic(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }

    @Unique
    private UUID azurelib$dragIdentity;

    @Unique
    private Map<Slot, ItemStack> azurelib$dragSlots;

    @Inject(method = "doClick", at = @At("HEAD"))
    private void azurelib$captureDragIdentity(int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        azurelib$dragIdentity = type == ClickType.QUICK_CRAFT ? AzItemIdentity.peek(self.getCarried()) : null;
        azurelib$dragSlots = null;

        if (azurelib$dragIdentity != null) {
            azurelib$dragSlots = new IdentityHashMap<>();

            for (Object entry : self.slots) {
                Slot slot = (Slot) entry;
                azurelib$dragSlots.put(slot, slot.getItem());
            }
        }
    }

    @Inject(method = "doClick", at = @At("RETURN"))
    private void azurelib$clearDragDuplicates(int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        UUID id = azurelib$dragIdentity;
        azurelib$dragIdentity = null;
        Map<Slot, ItemStack> previousSlots = azurelib$dragSlots;
        azurelib$dragSlots = null;

        if (id == null || !(type == ClickType.QUICK_CRAFT)) {
            return;
        }

        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        ItemStack retained = self.getCarried();

        if (!id.equals(AzItemIdentity.peek(retained))) {
            retained = null;
        }

        for (Object entry : self.slots) {
            Slot slot = (Slot) entry;
            ItemStack candidate = slot.getItem();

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
