package mod.azure.azurelib.hitbox;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;

import mod.azure.azurelib.platform.mc.Mc;

public final class AzHitboxPlatforms {

    public static final double PLATFORM_STEP = 0.5;

    private static final double STAND_EPSILON = 0.05;

    private static final double MAX_CARRY = 4.0;

    private static final double MAX_TURN = 90.0;

    private static volatile boolean collidersPresent;

    private AzHitboxPlatforms() {}

    static void markCollidersPresent() {
        collidersPresent = true;
    }

    public static boolean collidersPresent() {
        return collidersPresent;
    }

    public static boolean hasColliders(Entity entity) {
        if (!(entity instanceof AzHitboxHolder))
            return false;
        AzHitboxSet set = ((AzHitboxHolder) entity).getHitboxSet();
        return set != null && set.hasColliders();
    }

    public static boolean accepts(AzHitbox hitbox, Box bounds, Box moverBox) {
        return hitbox.collider() == AzHitboxCollider.SOLID
            || (hitbox.collider() == AzHitboxCollider.PLATFORM && moverBox.minY >= bounds.maxY - PLATFORM_STEP);
    }

    public static List<Box> appendColliders(Entity mover, Box area, List<Box> shapes) {
        if (!collidersPresent || noClip(mover))
            return shapes;
        Box moverBox = bounds(mover);
        List<Box> result = new ArrayList<>(shapes);
        forEachCollider(mover, area, (owner, hitbox, collision) -> {
            if (accepts(hitbox, collision, moverBox))
                result.add(collision);
        });
        return result;
    }

    public static boolean isSupported(Entity entity) {
        if (!collidersPresent || noClip(entity))
            return false;
        Box b = bounds(entity);
        Box area = makeBox(
            b.minX - .0625,
            b.minY - .55,
            b.minZ - .0625,
            b.maxX + .0625,
            b.minY + .0625,
            b.maxZ + .0625
        );
        boolean[] found = { false };
        forEachCollider(entity, area, (owner, hitbox, collision) -> {
            if (accepts(hitbox, collision, b))
                found[0] = true;
        });
        return found[0];
    }

    public static void tickPlatform(Entity platform) {
        if (!collidersPresent || !hasColliders(platform))
            return;
        AzHitboxState state = AzHitboxes.getLiveState(platform);
        if (state == null) {
            AzHitboxState stale = AzHitboxes.getState(platform);
            if (stale != null)
                stale.colliderHistoryTime = Long.MIN_VALUE;
            return;
        }
        AzHitboxHolder holder = (AzHitboxHolder) platform;
        long time = time(platform);
        boolean continuous = state.colliderHistoryTime == time - 1;
        AzOrientedBox[] boxes = state.worldBoxes(platform);
        for (int i = 0; i < boxes.length; i++) {
            AzHitbox hitbox = state.set().get(i);
            if (!hitbox.hasCollider())
                continue;
            AzOrientedBox box = boxes[i];
            if (box == null) {
                state.colliderHistoryValid[i] = false;
                continue;
            }
            Box b = box.bounds();
            double cx = box.centerX(), cz = box.centerZ(), top = b.maxY;
            net.minecraft.util.math.Vec3d axis = box.axisX();
            double heading = axis.x * axis.x + axis.z * axis.z < 1E-8 ? Double.NaN : Math.atan2(axis.z, axis.x);
            int o = i * 4;
            double[] h = state.colliderHistory;
            if (continuous && state.colliderHistoryValid[i]) {
                double dx = cx - h[o], dy = top - h[o + 1], dz = cz - h[o + 2];
                double turn = Double.isNaN(heading) || Double.isNaN(h[o + 3]) || !holder.shouldRotateHitboxRiders(
                    hitbox
                )
                    ? 0
                    : wrapDegrees(Math.toDegrees(heading - h[o + 3]));
                if (
                    (dx != 0 || dy != 0 || dz != 0 || turn != 0) && Math.abs(dx) < MAX_CARRY
                        && Math.abs(dy) < MAX_CARRY && Math.abs(dz) < MAX_CARRY && Math.abs(turn) < MAX_TURN
                ) {
                    carryRiders(platform, holder, hitbox, b, cx, cz, dx, dy, dz, turn);
                }
            }
            h[o] = cx;
            h[o + 1] = top;
            h[o + 2] = cz;
            h[o + 3] = heading;
            state.colliderHistoryValid[i] = true;
        }
        state.colliderHistoryTime = time;
    }

    private static void carryRiders(
        Entity platform,
        AzHitboxHolder holder,
        AzHitbox hitbox,
        Box b,
        double cx,
        double cz,
        double dx,
        double dy,
        double dz,
        double turn
    ) {
        double top = b.maxY, previousTop = top - dy;
        double low = Math.min(top, previousTop) - PLATFORM_STEP, high = Math.max(top, previousTop) + STAND_EPSILON;
        Box area = makeBox(
            Math.min(b.minX, b.minX - dx),
            low,
            Math.min(b.minZ, b.minZ - dz),
            Math.max(b.maxX, b.maxX - dx),
            high,
            Math.max(b.maxZ, b.maxZ - dz)
        );
        for (Object candidate : candidates(platform, area)) {
            if (!(candidate instanceof Entity))
                continue;
            Entity rider = (Entity) candidate;
            if (
                rider == platform || noClip(rider) || !onGround(rider) || isRiding(rider)
                    || !holder.canCollideWithHitbox(hitbox, rider) || !simulatesMovement(rider)
            )
                continue;
            Box rb = bounds(rider);
            if (rb.minY < low || rb.minY > high || !overlapsHorizontally(rb, area))
                continue;
            double mx = dx, mz = dz;
            if (turn != 0) {
                double radians = Math.toRadians(turn), cos = Math.cos(radians), sin = Math.sin(radians);
                double ox = Mc.x(rider) - (cx - dx), oz = Mc.z(rider) - (cz - dz);
                mx += ox * cos - oz * sin - ox;
                mz += ox * sin + oz * cos - oz;
                rider.yaw += (float) turn;
            }
            rider.move(mx, dy, mz);
            rider.onGround = true;
            rider.fallDistance = 0;
            if (rider.velocityY < 0)
                rider.velocityY = 0;
        }
    }

    private static boolean simulatesMovement(Entity e) {
        return !clientSide(e) || (e instanceof PlayerEntity && e == mod.azure.azurelib.util.client.ClientUtils
            .getClientPlayer());
    }

    private static double wrapDegrees(double degrees) {
        degrees %= 360.0;
        return degrees >= 180.0 ? degrees - 360.0 : degrees < -180.0 ? degrees + 360.0 : degrees;
    }

    private static boolean overlapsHorizontally(Box a, Box b) {
        return a.minX < b.maxX && a.maxX > b.minX && a.minZ < b.maxZ && a.maxZ > b.minZ;
    }

    private static boolean intersects(Box a, Box b) {
        return overlapsHorizontally(a, b) && a.minY < b.maxY && a.maxY > b.minY;
    }

    private interface ColliderVisitor {

        void visit(Entity owner, AzHitbox hitbox, Box bounds);
    }

    private static void forEachCollider(Entity mover, Box area, ColliderVisitor visitor) {
        for (Object candidate : candidates(mover, area)) {
            if (!(candidate instanceof Entity))
                continue;
            Entity owner = (Entity) candidate;
            if (owner == mover || !hasColliders(owner))
                continue;
            AzHitboxState state = AzHitboxes.getLiveState(owner);
            if (state == null)
                continue;
            AzHitboxHolder holder = (AzHitboxHolder) owner;
            AzOrientedBox[] boxes = state.worldBoxes(owner);
            for (int i = 0; i < boxes.length; i++) {
                AzHitbox hitbox = state.set().get(i);
                if (boxes[i] == null || !hitbox.hasCollider() || !holder.canCollideWithHitbox(hitbox, mover))
                    continue;
                Box collision = boxes[i].bounds();
                if (intersects(collision, area))
                    visitor.visit(owner, hitbox, collision);
            }
        }
    }

    private static List<?> candidates(Entity mover, Box area) {
        return AzHitboxCollision.findCandidates(area, search -> mover.world.getEntities(mover, search));
    }

    private static Box bounds(Entity e) {
        return e.boundingBox;
    }

    private static Box makeBox(double x, double y, double z, double X, double Y, double Z) {
        return Box.create(x, y, z, X, Y, Z);
    }

    private static boolean noClip(Entity e) {
        return Mc.noClip(e);
    }

    private static boolean onGround(Entity e) {
        return Mc.onGround(e);
    }

    private static boolean isRiding(Entity e) {
        return Mc.isRiding(e);
    }

    private static boolean clientSide(Entity e) {
        return Mc.isClientSide(Mc.world(e));
    }

    private static long time(Entity e) {
        return Mc.time(Mc.world(e));
    }
}
