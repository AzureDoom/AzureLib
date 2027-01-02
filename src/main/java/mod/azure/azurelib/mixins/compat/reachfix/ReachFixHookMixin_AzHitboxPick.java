package mod.azure.azurelib.mixins.compat.reachfix;

import com.google.common.base.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

import mod.azure.azurelib.hitbox.AzHitboxCollision;

@Pseudo
@Mixin(targets = "meldexun.reachfix.hook.client.EntityRendererHook", remap = false)
public abstract class ReachFixHookMixin_AzHitboxPick {

    @Inject(method = "getPointedEntity", at = @At("HEAD"), remap = false)
    private static void azurelib$beginPick(CallbackInfoReturnable<RayTraceResult> cir) {
        AzHitboxCollision.begin(AzHitboxCollision.Query.PICK);
    }

    @Redirect(
        method = "getPointedEntity", remap = false, at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;getEntitiesInAABBexcluding(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Lcom/google/common/base/Predicate;)Ljava/util/List;",
            remap = true
        )
    )
    private static List<Entity> azurelib$widenCandidateSearch(
        World world,
        Entity except,
        AxisAlignedBB area,
        Predicate<? super Entity> filter
    ) {
        return AzHitboxCollision.findCandidates(area, box -> world.getEntitiesInAABBexcluding(except, box, filter));
    }

    @Redirect(
        method = "getPointedEntity", remap = false, at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;getLowestRidingEntity()Lnet/minecraft/entity/Entity;",
            ordinal = 1,
            remap = true
        )
    )
    private static Entity azurelib$captureCandidate(Entity candidate) {
        AzHitboxCollision.captureCandidate(candidate);
        return candidate.getLowestRidingEntity();
    }

    @Redirect(
        method = "getPointedEntity", remap = false, at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/AxisAlignedBB;calculateIntercept(Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/RayTraceResult;",
            remap = true
        )
    )
    private static RayTraceResult azurelib$clipHitboxes(AxisAlignedBB box, Vec3d from, Vec3d to) {
        return AzHitboxCollision.clip(box, from, to, () -> box.calculateIntercept(from, to));
    }

    @Redirect(
        method = "getPointedEntity", remap = false, at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/AxisAlignedBB;contains(Lnet/minecraft/util/math/Vec3d;)Z",
            remap = true
        )
    )
    private static boolean azurelib$containsHitboxes(AxisAlignedBB box, Vec3d point) {
        return AzHitboxCollision.contains(box, point, () -> box.contains(point));
    }

    @Inject(method = "getPointedEntity", at = @At("RETURN"), remap = false)
    private static void azurelib$endPick(CallbackInfoReturnable<RayTraceResult> cir) {
        AzHitboxCollision.endQuery();
    }
}
