package mod.azure.azurelib.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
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
        method = "moveEntity", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;getCollidingBoundingBoxes(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;"
        )
    )
    private List<AxisAlignedBB> azurelib$addHitboxColliders(World world, Entity p_72945_1_, AxisAlignedBB p_72945_2_) {
        return AzHitboxPlatforms.appendColliders(
            p_72945_1_,
            p_72945_2_,
            world.getCollidingBoundingBoxes(p_72945_1_, p_72945_2_)
        );
    }

    @Inject(method = "onUpdate", at = @At("TAIL"))
    private void azurelib$carryHitboxRiders(CallbackInfo ci) {
        AzHitboxPlatforms.tickPlatform((Entity) (Object) this);
    }
}
