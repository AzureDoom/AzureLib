package mod.azure.azurelib.mixins.client;

import net.minecraft.client.entity.mob.player.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.azurelib.hitbox.AzHitboxDamageTracker;
import mod.azure.azurelib.hitbox.client.AzHitboxClientHooks;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin_AzHitboxes {

    @Inject(method = "attack(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void azurelib$beginMelee(Entity target, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        AzHitboxClientHooks.onAttack(self, target);
        AzHitboxDamageTracker.beginMelee(self, target);
    }

    @Inject(method = "attack(Lnet/minecraft/entity/Entity;)V", at = @At("RETURN"))
    private void azurelib$endMelee(Entity target, CallbackInfo ci) {
        AzHitboxDamageTracker.endMelee();
    }
}
