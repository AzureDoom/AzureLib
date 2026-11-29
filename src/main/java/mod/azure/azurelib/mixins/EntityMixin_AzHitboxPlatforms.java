package mod.azure.azurelib.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

import mod.azure.azurelib.hitbox.AzHitboxPlatforms;

@Mixin(Entity.class)
public abstract class EntityMixin_AzHitboxPlatforms {

    @Redirect(
        method = "move", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;getCollisions(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/Box;)Ljava/util/List;"
        )
    )
    private List<Box> azurelib$addHitboxColliders(World world, Entity entity, Box shape) {
        return AzHitboxPlatforms.appendColliders(entity, shape, world.getCollisions(entity, shape));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void azurelib$carryHitboxRiders(CallbackInfo ci) {
        AzHitboxPlatforms.tickPlatform((Entity) (Object) this);
    }
}
