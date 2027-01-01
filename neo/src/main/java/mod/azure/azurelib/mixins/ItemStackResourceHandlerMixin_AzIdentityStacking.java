package mod.azure.azurelib.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = ItemStackResourceHandler.class, remap = false)
public abstract class ItemStackResourceHandlerMixin_AzIdentityStacking {

    @WrapOperation(
        method = "insert(ILnet/neoforged/neoforge/transfer/item/ItemResource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)I",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/transfer/item/ItemResource;matches(Lnet/minecraft/world/item/ItemStack;)Z",
            remap = false
        ),
        remap = false
    )
    private boolean azurelib$allowItemStackInsertion(
        ItemResource resource,
        ItemStack stack,
        Operation<Boolean> original
    ) {
        return original.call(resource, stack) || AzItemIdentity.canStackIgnoringIdentity(stack, resource.toStack());
    }
}
