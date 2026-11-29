package mod.azure.azurelib.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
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
            target = "Lnet/minecraft/world/World;getCollisionBoxes(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;)Ljava/util/List;"
        )
    )
    private List<AxisAlignedBB> azurelib$addHitboxColliders(World world, Entity mover, AxisAlignedBB area) {
        return AzHitboxPlatforms.appendColliders(mover, area, world.getCollisionBoxes(mover, area));
    }

    @Inject(method = "onUpdate", at = @At("TAIL"))
    private void azurelib$carryHitboxRiders(CallbackInfo ci) {
        AzHitboxPlatforms.tickPlatform((Entity) (Object) this);
    }
}
