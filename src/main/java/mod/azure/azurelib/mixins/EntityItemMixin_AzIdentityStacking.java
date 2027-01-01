package mod.azure.azurelib.mixins;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = EntityItem.class)
public abstract class EntityItemMixin_AzIdentityStacking {

    @Redirect(
        method = "combineItems",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;hasTagCompound()Z")
    )
    private boolean azurelib$ignoreIdentity(ItemStack stack, EntityItem other) {
        EntityItem self = (EntityItem) (Object) this;
        return stack.hasTagCompound()
            && !AzItemIdentity.canStackIgnoringIdentity(self.getEntityItem(), other.getEntityItem());
    }
}
