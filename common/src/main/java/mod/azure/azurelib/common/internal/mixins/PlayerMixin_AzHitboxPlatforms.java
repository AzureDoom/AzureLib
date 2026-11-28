package mod.azure.azurelib.common.internal.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import mod.azure.azurelib.common.hitbox.AzHitboxPlatforms;

@Mixin(Player.class)
public abstract class PlayerMixin_AzHitboxPlatforms {

    @WrapOperation(
        method = { "canFallAtLeast", "isAboveGround", "maybeBackOffFromEdge" }, at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"
        ), require = 0
    )
    private boolean azurelib$sneakOnHitboxColliders(
        Level level,
        Entity entity,
        AABB area,
        Operation<Boolean> original
    ) {
        return original.call(level, entity, area) && !AzHitboxPlatforms.blocksFall(entity, area);
    }
}
