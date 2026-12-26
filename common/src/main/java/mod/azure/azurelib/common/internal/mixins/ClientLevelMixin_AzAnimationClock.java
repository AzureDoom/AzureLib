package mod.azure.azurelib.common.internal.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.azurelib.common.animation.AzAnimationClock;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin_AzAnimationClock {

    @Inject(method = "tick", at = @At("HEAD"))
    private void azurelib$tickAnimationClock(CallbackInfo ci) {
        AzAnimationClock.tick((ClientLevel) (Object) this);
    }
}
