package mod.azure.azurelib.common.hitbox;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

public final class AzHitboxPlatforms {

    public static final double PLATFORM_STEP = 0.5;

    private static final double STAND_EPSILON = 0.05;

    private static final double MAX_CARRY = 4.0;

    private static final double MAX_TURN = 90.0;

    private static volatile boolean collidersPresent;

    private AzHitboxPlatforms() {
        throw new UnsupportedOperationException();
    }

    static void markCollidersPresent() {
        collidersPresent = true;
    }

    public static boolean collidersPresent() {
        return collidersPresent;
    }

    public static boolean hasColliders(Entity entity) {
        if (!(entity instanceof AzHitboxHolder holder)) {
            return false;
        }

        var set = holder.getHitboxSet();
        return set != null && set.hasColliders();
    }

    public static boolean accepts(AzHitbox hitbox, AABB bounds, AABB moverBox) {
        return switch (hitbox.collider()) {
            case NONE -> false;
            case SOLID -> true;
            case PLATFORM -> moverBox.minY >= bounds.maxY - PLATFORM_STEP;
        };
    }

    public static List<VoxelShape> appendColliders(Entity mover, AABB area, List<VoxelShape> shapes) {
        if (!collidesWithHitboxes(mover)) {
            return shapes;
        }

        var moverBox = mover.getBoundingBox();
        var extra = new ArrayList<VoxelShape>();

        forEachCollider(mover, area, (owner, hitbox, index, bounds) -> {
            if (accepts(hitbox, bounds, moverBox)) {
                extra.add(Shapes.create(bounds));
            }

            return false;
        });

        if (extra.isEmpty()) {
            return shapes;
        }

        var result = new ArrayList<VoxelShape>(shapes.size() + extra.size());
        result.addAll(shapes);
        result.addAll(extra);
        return result;
    }

    public static Vec3 resolveStanding(Entity mover, Vec3 movement, Vec3 result) {
        if (!collidesWithHitboxes(mover) || movement.y > 0 || result.y > 0) {
            return result;
        }

        var box = mover.getBoundingBox();
        var moved = box.move(result.x, result.y, result.z);
        var area = new AABB(
            moved.minX,
            Math.min(moved.minY, box.minY),
            moved.minZ,
            moved.maxX,
            box.minY + PLATFORM_STEP,
            moved.maxZ
        );
        var best = new double[] { Double.NEGATIVE_INFINITY };

        forEachCollider(mover, area, (owner, hitbox, index, bounds) -> {
            var top = bounds.maxY;

            if (
                top > moved.minY && top <= box.minY + PLATFORM_STEP && accepts(hitbox, bounds, box)
                    && overlapsHorizontally(moved, bounds) && top > best[0]
            ) {
                best[0] = top;
            }

            return false;
        });

        if (best[0] == Double.NEGATIVE_INFINITY) {
            return result;
        }

        var lift = best[0] - box.minY;

        if (!mover.level().noCollision(mover, box.move(result.x, lift, result.z))) {
            return result;
        }

        return new Vec3(result.x, lift, result.z);
    }

    public static boolean blocksFall(Entity entity, AABB area) {
        if (!collidersPresent || entity.noPhysics || entity.isSpectator()) {
            return false;
        }

        var moverBox = entity.getBoundingBox();
        var found = new boolean[1];

        forEachCollider(entity, area, (owner, hitbox, index, bounds) -> {
            if (accepts(hitbox, bounds, moverBox)) {
                found[0] = true;
                return true;
            }

            return false;
        });

        return found[0];
    }

    public static boolean isSupported(Entity entity) {
        if (!collidersPresent) {
            return false;
        }

        var area = entity.getBoundingBox().inflate(0.0625).expandTowards(0, -0.55, 0);
        var found = new boolean[1];

        forEachCollider(entity, area, (owner, hitbox, index, bounds) -> {
            found[0] = true;
            return true;
        });

        return found[0];
    }

    public static void tickPlatform(Entity platform) {
        if (!collidersPresent || !hasColliders(platform)) {
            return;
        }

        var state = AzHitboxes.getLiveState(platform);

        if (state == null) {
            var stale = AzHitboxes.getState(platform);

            if (stale != null) {
                stale.colliderHistoryTime = Long.MIN_VALUE;
            }

            return;
        }

        var holder = (AzHitboxHolder) platform;
        var set = state.set();
        var boxes = state.worldBoxes(platform);
        var gameTime = platform.level().getGameTime();
        var continuous = state.colliderHistoryTime == gameTime - 1;
        var history = state.colliderHistory;
        var valid = state.colliderHistoryValid;

        for (int i = 0; i < boxes.length; i++) {
            var hitbox = set.get(i);

            if (!hitbox.hasCollider()) {
                continue;
            }

            var box = boxes[i];

            if (box == null) {
                valid[i] = false;
                continue;
            }

            var bounds = box.bounds();
            var cx = box.centerX();
            var cz = box.centerZ();
            var top = bounds.maxY;
            var heading = heading(box);
            var o = i * 4;

            if (continuous && valid[i]) {
                var dx = cx - history[o];
                var dy = top - history[o + 1];
                var dz = cz - history[o + 2];
                var previousHeading = history[o + 3];
                var turn = Double.isNaN(heading) || Double.isNaN(previousHeading)
                    || !holder.shouldRotateHitboxRiders(hitbox)
                        ? 0
                        : Mth.wrapDegrees(Math.toDegrees(heading - previousHeading));

                if (
                    (dx != 0 || dy != 0 || dz != 0 || turn != 0)
                        && Math.abs(dx) < MAX_CARRY && Math.abs(dy) < MAX_CARRY && Math.abs(dz) < MAX_CARRY
                        && Math.abs(turn) < MAX_TURN
                ) {
                    carryRiders(platform, holder, hitbox, bounds, cx, cz, dx, dy, dz, turn);
                }
            }

            history[o] = cx;
            history[o + 1] = top;
            history[o + 2] = cz;
            history[o + 3] = heading;
            valid[i] = true;
        }

        state.colliderHistoryTime = gameTime;
    }

    private static void carryRiders(
        Entity platform,
        AzHitboxHolder holder,
        AzHitbox hitbox,
        AABB bounds,
        double centerX,
        double centerZ,
        double dx,
        double dy,
        double dz,
        double turn
    ) {
        var top = bounds.maxY;
        var previousTop = top - dy;
        var low = Math.min(top, previousTop) - PLATFORM_STEP;
        var high = Math.max(top, previousTop) + STAND_EPSILON;
        var area = new AABB(bounds.minX, low, bounds.minZ, bounds.maxX, high, bounds.maxZ);
        var riders = platform.level().getEntities(platform, area, entity -> {
            if (!isCarriable(entity, platform) || !holder.canCollideWithHitbox(hitbox, entity)) {
                return false;
            }

            var feet = entity.getBoundingBox().minY;
            return feet >= low && feet <= high && overlapsHorizontally(entity.getBoundingBox(), bounds);
        });

        var radians = Math.toRadians(turn);
        var cos = Math.cos(radians);
        var sin = Math.sin(radians);
        var previousX = centerX - dx;
        var previousZ = centerZ - dz;

        for (var rider : riders) {
            var moveX = dx;
            var moveZ = dz;

            if (turn != 0) {
                var offsetX = rider.getX() - previousX;
                var offsetZ = rider.getZ() - previousZ;
                moveX += offsetX * cos - offsetZ * sin - offsetX;
                moveZ += offsetX * sin + offsetZ * cos - offsetZ;

                var yaw = (float) turn;
                rider.setYRot(rider.getYRot() + yaw);
                rider.setYHeadRot(rider.getYHeadRot() + yaw);

                if (rider instanceof LivingEntity living) {
                    living.setYBodyRot(living.yBodyRot + yaw);
                }
            }

            rider.move(MoverType.SHULKER_BOX, new Vec3(moveX, dy, moveZ));
            rider.setOnGround(true);
            rider.resetFallDistance();

            var velocity = rider.getDeltaMovement();

            if (velocity.y < 0) {
                rider.setDeltaMovement(velocity.x, 0, velocity.z);
            }
        }
    }

    private static boolean isCarriable(Entity entity, Entity platform) {
        return entity != platform && entity.onGround() && !entity.isPassenger() && !entity.noPhysics
            && !entity.isSpectator() && !entity.isPassengerOfSameVehicle(platform) && simulatesMovement(entity);
    }

    private static boolean simulatesMovement(Entity entity) {
        if (entity.level().isClientSide()) {
            return entity instanceof Player player ? player.isLocalPlayer() : entity.isControlledByLocalInstance();
        }

        return !(entity instanceof Player) && entity.isControlledByLocalInstance();
    }

    private static boolean collidesWithHitboxes(Entity mover) {
        if (!collidersPresent || mover.noPhysics || mover.isSpectator()) {
            return false;
        }

        return mover.level().isClientSide() || !(mover instanceof Player);
    }

    private static double heading(AzOrientedBox box) {
        var axis = box.axisX();
        var horizontal = axis.x * axis.x + axis.z * axis.z;

        return horizontal < 1.0E-8 ? Double.NaN : Math.atan2(axis.z, axis.x);
    }

    private static boolean overlapsHorizontally(AABB a, AABB b) {
        return a.minX < b.maxX && a.maxX > b.minX && a.minZ < b.maxZ && a.maxZ > b.minZ;
    }

    @FunctionalInterface
    private interface ColliderVisitor {

        boolean visit(Entity owner, AzHitbox hitbox, int index, AABB bounds);
    }

    private static void forEachCollider(Entity mover, AABB area, ColliderVisitor visitor) {
        var level = mover.level();
        var candidates = AzHitboxCollision.findCandidates(
            area,
            search -> level.getEntities(mover, search, AzHitboxPlatforms::hasColliders)
        );

        for (var owner : candidates) {
            if (owner == mover || mover.isPassengerOfSameVehicle(owner)) {
                continue;
            }

            var state = AzHitboxes.getLiveState(owner);

            if (state == null) {
                continue;
            }

            var holder = (AzHitboxHolder) owner;
            var set = state.set();
            var boxes = state.worldBoxes(owner);

            for (int i = 0; i < boxes.length; i++) {
                var hitbox = set.get(i);

                if (boxes[i] == null || !hitbox.hasCollider() || !holder.canCollideWithHitbox(hitbox, mover)) {
                    continue;
                }

                var bounds = boxes[i].bounds();

                if (bounds.intersects(area) && visitor.visit(owner, hitbox, i, bounds)) {
                    return;
                }
            }
        }
    }
}
