package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import mod.azure.azurelib.common.animation.cache.AzItemIdentity;

@Mixin(value = ItemHandlerHelper.class, remap = false)
public abstract class ItemHandlerHelperMixin_AzIdentityStacking {

    @Redirect(
        method = "insertItemStacked",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
            remap = false
        ),
        remap = false
    )
    private static boolean azurelib$stackingEquals(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }
}
