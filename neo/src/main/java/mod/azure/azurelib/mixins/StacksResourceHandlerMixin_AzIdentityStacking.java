package mod.azure.azurelib.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.StacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.resource.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.azurelib.animation.cache.AzItemIdentity;

@Mixin(value = StacksResourceHandler.class, remap = false)
public abstract class StacksResourceHandlerMixin_AzIdentityStacking {

    @WrapOperation(
        method = "insert",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/transfer/StacksResourceHandler;matches(Ljava/lang/Object;Lnet/neoforged/neoforge/transfer/resource/Resource;)Z",
            remap = false
        ),
        remap = false
    )
    private boolean azurelib$allowItemStackInsertion(
        StacksResourceHandler<?, ?> handler,
        Object stack,
        Resource resource,
        Operation<Boolean> original
    ) {
        return original.call(handler, stack, resource)
            || (handler instanceof ItemStacksResourceHandler && stack instanceof ItemStack itemStack
                && resource instanceof ItemResource itemResource
                && AzItemIdentity.canStackIgnoringIdentity(itemStack, itemResource.toStack()));
    }

    @WrapOperation(
        method = "insert",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/transfer/StacksResourceHandler;getStackFrom(Lnet/neoforged/neoforge/transfer/resource/Resource;I)Ljava/lang/Object;",
            remap = false
        ),
        remap = false
    )
    private Object azurelib$preserveInsertedIdentity(
        StacksResourceHandler<?, ?> handler,
        Resource resource,
        int count,
        Operation<Object> original,
        @Local(argsOnly = true, ordinal = 0) int index
    ) {
        Object result = original.call(handler, resource, count);

        if (
            handler instanceof ItemStacksResourceHandler && result instanceof ItemStack stack
                && handler.getResource(index) instanceof ItemResource previous && !previous.isEmpty()
        ) {
            AzItemIdentity.preserveMergeIdentity(previous.toStack(), stack);
        }

        return result;
    }
}
