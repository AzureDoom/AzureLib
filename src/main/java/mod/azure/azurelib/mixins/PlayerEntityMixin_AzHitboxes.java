package mod.azure.azurelib.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.azurelib.hitbox.AzHitboxInteractions;
import mod.azure.azurelib.hitbox.client.AzHitboxClientHooks;
import mod.azure.azurelib.platform.mc.McClient;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin_AzHitboxes {

    @Inject(method = "interact(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void azurelib$interactHitbox(Entity target, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;

        if (self == McClient.player()) {
            AzHitboxClientHooks.onInteract(self, target);
        }

        if (AzHitboxInteractions.interact(self, target)) {
            ci.cancel();
        }
    }
}
