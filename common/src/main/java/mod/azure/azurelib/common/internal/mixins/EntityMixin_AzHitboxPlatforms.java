package mod.azure.azurelib.common.internal.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

import mod.azure.azurelib.common.hitbox.AzHitboxPlatforms;

@Mixin(Entity.class)
public abstract class EntityMixin_AzHitboxPlatforms {

    @ModifyExpressionValue(
        method = "collide", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
        )
    )
    private List<VoxelShape> azurelib$addHitboxColliders(
        List<VoxelShape> original,
        @Local(argsOnly = true) Vec3 movement
    ) {
        Entity self = (Entity) (Object) this;

        if (!AzHitboxPlatforms.collidersPresent()) {
            return original;
        }

        return AzHitboxPlatforms.appendColliders(self, self.getBoundingBox().expandTowards(movement), original);
    }

    @ModifyReturnValue(method = "collide", at = @At("RETURN"))
    private Vec3 azurelib$standOnHitboxColliders(Vec3 result, @Local(argsOnly = true) Vec3 movement) {
        if (!AzHitboxPlatforms.collidersPresent()) {
            return result;
        }

        return AzHitboxPlatforms.resolveStanding((Entity) (Object) this, movement, result);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void azurelib$carryHitboxRiders(CallbackInfo ci) {
        AzHitboxPlatforms.tickPlatform((Entity) (Object) this);
    }
}
