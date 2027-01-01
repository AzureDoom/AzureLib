package mod.azure.azurelib.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin_AzIdentityStacking {

    @WrapOperation(
        method = "canMergeItems",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private static boolean azurelib$stackingEqualsStatic(ItemStack a, ItemStack b, Operation<Boolean> original) {
        return original.call(a, b) || AzItemIdentity.canStackIgnoringIdentity(a, b);
    }
}
