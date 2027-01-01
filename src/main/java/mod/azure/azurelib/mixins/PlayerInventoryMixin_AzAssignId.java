package mod.azure.azurelib.mixins;

import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.entity.mob.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.azurelib.animation.cache.AzIdentityRegistry;
import mod.azure.azurelib.animation.cache.AzItemIdentity;
import mod.azure.azurelib.platform.mc.Mc;

@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryMixin_AzAssignId {

    @Shadow
    public ItemStack[] items;

    @Shadow
    public ItemStack[] armor;

    @Shadow
    private PlayerEntity player;

    @Inject(method = "tick", at = @At("HEAD"))
    private void azurelib$assignIds(CallbackInfo ci) {
        World world = this.player == null ? null : Mc.world(this.player);

        if (world == null || Mc.isClientSide(world)) {
            return;
        }

        azurelib$assignIds(this.items);
        azurelib$assignIds(this.armor);
    }

    @Unique
    private static void azurelib$assignIds(ItemStack[] stacks) {
        for (ItemStack stack : stacks) {
            if (
                stack != null && AzIdentityRegistry.hasIdentity(Mc.item(stack)) && !AzItemIdentity.hasPersistentId(
                    stack
                )
            ) {
                AzItemIdentity.getOrCreate(stack);
            }
        }
    }
}
