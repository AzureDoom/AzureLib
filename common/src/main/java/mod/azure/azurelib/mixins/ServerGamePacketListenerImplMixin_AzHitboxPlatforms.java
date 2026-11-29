package mod.azure.azurelib.mixins;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import mod.azure.azurelib.hitbox.AzHitboxPlatforms;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin_AzHitboxPlatforms {

    @Inject(method = "noBlocksAround", at = @At("HEAD"), cancellable = true, require = 0)
    private void azurelib$standingOnHitboxCollider(Entity p_9794_, CallbackInfoReturnable<Boolean> cir) {
        if (AzHitboxPlatforms.isSupported(p_9794_)) {
            cir.setReturnValue(false);
        }
    }
}
