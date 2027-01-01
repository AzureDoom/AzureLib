package mod.azure.azurelib.mixins;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityHopper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = TileEntityHopper.class)
public abstract class TileEntityHopperMixin_AzIdentityStacking {

    @Redirect(
        method = "areItemStacksEqualItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;areItemStackTagsEqual(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"
        )
    )
    private static boolean azurelib$stackingEqualsStatic(ItemStack a, ItemStack b) {
        return AzItemIdentity.stackingEquals(a, b);
    }
}
