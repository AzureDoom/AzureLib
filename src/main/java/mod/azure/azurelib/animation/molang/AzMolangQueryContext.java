package mod.azure.azurelib.animation.molang;

import net.minecraft.command.IEntitySelector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import mod.azure.azurelib.animation.AzAnimationContext;
import mod.azure.azurelib.animation.AzAnimator;
import mod.azure.azurelib.animation.AzAnimatorAccessor;
import mod.azure.azurelib.core.molang.MolangArray;
import mod.azure.azurelib.core.molang.MolangQueryContext;
import mod.azure.azurelib.core.molang.MolangScope;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.model.AzBoneSnapshot;
import mod.azure.azurelib.render.item.AzItemDisplayContext;
import mod.azure.azurelib.util.AzEquipmentSlot;
import mod.azure.azurelib.util.math.Mth;

/**
 * AzureLib's {@link MolangQueryContext}: answers query functions for whatever animatable is currently being animated.
 * <p>
 * There is one shared instance, re-bound by each animator right before it evaluates its animations (see
 * {@link AzAnimator#applyMolangQueries}), so binding allocates nothing. Render thread only.
 * </p>
 * <p>
 * It also carries the rest of the evaluation context Molang needs:
 * </p>
 * <ul>
 * <li>The arrow operator ({@code t.pig->q.health}) pushes another entity: queries then read that entity, and
 * {@code variable.*} reads that entity's own Molang scope if it has an AzureLib animator.</li>
 * <li>{@code this} is the value the bone channel being sampled currently holds, in keyframe units (degrees offset from
 * the bind rotation, position offset, scale). That is the pose the bone ended the previous frame on, so
 * {@code math.lerp(this, 45, 0.2)} eases toward 45 over successive frames. Outside keyframe sampling it is 0.</li>
 * <li>While an item renders, the entity holding it and its display context. Item animations then answer entity queries
 * for the holder, as Bedrock attachables do, and {@code query.is_first_person} reflects the item's own view.</li>
 * </ul>
 */
public final class AzMolangQueryContext extends MolangQueryContext {

    public static final AzMolangQueryContext INSTANCE = new AzMolangQueryContext();

    /** Upper bound on {@code query.get_nearby_entities} radius, to keep a typo from scanning half the world. */
    public static final double MAX_NEARBY_RADIUS = 64;

    private static final AzEquipmentSlot[] ARMOR_SLOTS = {
        AzEquipmentSlot.HEAD,
        AzEquipmentSlot.CHEST,
        AzEquipmentSlot.LEGS,
        AzEquipmentSlot.FEET
    };

    private static final int ROTATION = 0;

    private static final int POSITION = 1;

    private static final int SCALE = 2;

    /** Used for {@code variable.*} when the arrow targets an entity without an AzureLib animator. */
    private static final MolangScope DETACHED_SCOPE = new MolangScope();

    private Entity entity;

    /**
     * {@link #entity} as an {@link EntityLivingBase}. Not {@link EntityLiving}, which is only mobs and would leave out
     * players.
     */
    private EntityLivingBase livingEntity;

    private float partialTicks;

    private Entity[] pushedEntities = new Entity[4];

    private MolangScope[] pushedScopes = new MolangScope[4];

    private int pushDepth;

    private Entity cachedTarget;

    private boolean targetResolved;

    private AzBone channelBone;

    private int channelTransform;

    private int channelAxis;

    private EntityLivingBase[] itemHolders = new EntityLivingBase[4];

    private int itemHolderDepth;

    private AzItemDisplayContext itemDisplayContext;

    private AzMolangQueryContext() {}

    /**
     * Makes this the active query context for the animatable about to be animated, and re-binds the entity queries so
     * none of them keeps a value memoized for a previous animatable.
     *
     * @param entity       the entity being animated, or {@code null} for items, blocks and other non-entities
     * @param partialTicks the current partial tick
     */
    public void bind(Entity entity, float partialTicks) {
        setEntity(entity);
        this.partialTicks = partialTicks;
        this.pushDepth = 0;
        MolangQueryContext.setCurrent(this);
        AzEntityMolangQueries.bind();
    }

    private void setEntity(Entity entity) {
        this.entity = entity;
        this.livingEntity = entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
        this.cachedTarget = null;
        this.targetResolved = false;
    }

    /**
     * @return the entity being animated (or the arrow operator's entity), or {@code null} if the animatable isn't an
     *         entity
     */
    public Entity entity() {
        return entity;
    }

    /**
     * @return {@link #entity()} if it is an {@link EntityLivingBase}, else {@code null}
     */
    public EntityLivingBase livingEntity() {
        return livingEntity;
    }

    public float partialTicks() {
        return partialTicks;
    }

    // Arrow operator

    @Override
    public boolean isEntity(Object object) {
        return object instanceof Entity && !((Entity) object).isDead;
    }

    @Override
    public boolean pushEntity(Object object) {
        if (!isEntity(object)) {
            return false;
        }

        Entity target = (Entity) object;

        if (pushDepth == pushedEntities.length) {
            pushedEntities = Arrays.copyOf(pushedEntities, pushDepth * 2);
            pushedScopes = Arrays.copyOf(pushedScopes, pushDepth * 2);
        }

        pushedEntities[pushDepth] = entity;
        pushedScopes[pushDepth] = MolangScope.setCurrent(scopeOf(target));
        pushDepth++;

        setEntity(target);
        AzEntityMolangQueries.bind();
        return true;
    }

    @Override
    public void popEntity() {
        if (pushDepth == 0) {
            return;
        }

        pushDepth--;
        Entity previous = pushedEntities[pushDepth];
        MolangScope.setCurrent(pushedScopes[pushDepth]);
        pushedEntities[pushDepth] = null;
        pushedScopes[pushDepth] = null;

        setEntity(previous);
        AzEntityMolangQueries.bind();
    }

    private static MolangScope scopeOf(Entity target) {
        AzAnimator<UUID, Entity> animator = AzAnimatorAccessor.getOrNull(target);
        AzAnimationContext<Entity> context = animator == null ? null : animator.findContext(target.getUniqueID());

        if (context != null) {
            return context.molangScope();
        }

        DETACHED_SCOPE.clear();
        return DETACHED_SCOPE;
    }

    // this

    /**
     * Supplies {@code this} for the keyframe values about to be read: the given bone channel's current value.
     *
     * @param transform 0 = rotation, 1 = position, 2 = scale
     * @param axis      0 = x, 1 = y, 2 = z
     */
    public void bindChannel(AzBone bone, int transform, int axis) {
        this.channelBone = bone;
        this.channelTransform = transform;
        this.channelAxis = axis;
    }

    public void clearChannel() {
        this.channelBone = null;
    }

    @Override
    public double thisValue() {
        AzBone bone = channelBone;

        if (bone == null) {
            return 0;
        }

        switch (channelTransform) {
            case ROTATION: {
                AzBoneSnapshot initial = bone.getInitialAzSnapshot();
                float radians;

                switch (channelAxis) {
                    case 0:
                        radians = bone.getRotX() - initial.getRotX();
                        break;
                    case 1:
                        radians = bone.getRotY() - initial.getRotY();
                        break;
                    default:
                        radians = bone.getRotZ() - initial.getRotZ();
                        break;
                }

                double degrees = Math.toDegrees(radians);
                // Keyframe X and Y rotations are flipped when baked; undo that so this matches what the file wrote.
                return channelAxis == 2 ? degrees : -degrees;
            }
            case POSITION:
                return axis(bone.getPosX(), bone.getPosY(), bone.getPosZ(), channelAxis);
            case SCALE:
                return axis(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ(), channelAxis);
            default:
                return 0;
        }
    }

    // Item rendering

    /**
     * Records the entity holding the item about to render; matched by {@link #popItemHolder()}. Called from
     * {@code AzItemRendererAdapter#renderItem}, which gets the holder from Forge's {@code IItemRenderer} data.
     */
    public void pushItemHolder(EntityLivingBase holder) {
        if (itemHolderDepth == itemHolders.length) {
            itemHolders = Arrays.copyOf(itemHolders, itemHolderDepth * 2);
        }

        itemHolders[itemHolderDepth++] = holder;
    }

    public void popItemHolder() {
        if (itemHolderDepth > 0) {
            itemHolders[--itemHolderDepth] = null;
        }
    }

    /**
     * @return the entity holding the item being rendered, or {@code null}. In first person this falls back to the
     *         render view entity.
     */
    public EntityLivingBase itemHolder() {
        EntityLivingBase holder = itemHolderDepth > 0 ? itemHolders[itemHolderDepth - 1] : null;

        if (holder == null && itemDisplayContext != null && itemDisplayContext.isFirstPerson()) {
            return Minecraft.getMinecraft().renderViewEntity;
        }

        return holder;
    }

    /**
     * Sets the display context of the item being rendered, or {@code null} once it is done.
     *
     * @return the previous value, to hand back once rendering finishes
     */
    public AzItemDisplayContext setItemDisplayContext(AzItemDisplayContext context) {
        AzItemDisplayContext previous = this.itemDisplayContext;
        this.itemDisplayContext = context;
        return previous;
    }

    public AzItemDisplayContext itemDisplayContext() {
        return itemDisplayContext;
    }

    // Targets

    /**
     * The current entity's attack target: {@link AzMolangTargetProvider#getMolangTarget()} if it implements it,
     * otherwise {@link EntityLiving#getAttackTarget()} (new AI), then {@link EntityCreature#getEntityToAttack()} (the
     * old AI many 1.6.4 mobs still use). Resolved once per binding.
     */
    public Entity target() {
        if (!targetResolved) {
            targetResolved = true;
            cachedTarget = resolveTarget(entity);
        }

        return cachedTarget;
    }

    private static Entity resolveTarget(Entity entity) {
        Entity target = null;

        if (entity instanceof AzMolangTargetProvider) {
            target = ((AzMolangTargetProvider) entity).getMolangTarget();
        } else {
            if (entity instanceof EntityLiving) {
                target = ((EntityLiving) entity).getAttackTarget();
            }

            if (target == null && entity instanceof EntityCreature) {
                target = ((EntityCreature) entity).getEntityToAttack();
            }
        }

        return target == null || target.isDead || target == entity ? null : target;
    }

    /**
     * Pitch, in degrees, the current entity would need to look at its target's eyes (negative is up), or 0 without a
     * target. Same convention as {@code query.head_x_rotation}.
     */
    public double targetXRotation() {
        Entity target = target();

        if (entity == null || target == null) {
            return 0;
        }

        double dx = lerpX(target) - lerpX(entity);
        double dy = eyeY(target) - eyeY(entity);
        double dz = lerpZ(target) - lerpZ(entity);
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        return Mth.wrapDegrees(-(Math.atan2(dy, horizontal) * Mth.RAD_TO_DEG));
    }

    /**
     * World yaw, in degrees, the current entity would need to face its target, or 0 without a target. Same convention
     * as {@code query.body_y_rotation}; subtract that (with {@code math.min_angle}) for a body-relative angle.
     */
    public double targetYRotation() {
        Entity target = target();

        if (entity == null || target == null) {
            return 0;
        }

        return Mth.wrapDegrees(
            Math.atan2(lerpZ(target) - lerpZ(entity), lerpX(target) - lerpX(entity)) * Mth.RAD_TO_DEG - 90
        );
    }

    private double lerpX(Entity entity) {
        return Mth.lerp(partialTicks, entity.prevPosX, entity.posX);
    }

    private double lerpY(Entity entity) {
        return Mth.lerp(partialTicks, entity.prevPosY, entity.posY);
    }

    private double lerpZ(Entity entity) {
        return Mth.lerp(partialTicks, entity.prevPosZ, entity.posZ);
    }

    /** Eye height the way 1.6.4's look helpers compute it: {@code posY + getEyeHeight()}. */
    private double eyeY(Entity entity) {
        return lerpY(entity) + entity.getEyeHeight();
    }

    // Collections

    /**
     * Entities within {@code radius} blocks of the current entity, nearest first, as a Molang array.
     *
     * @param filter      an entity id such as {@code minecraft:pig}, or {@code null} for all. 1.6.4 names entities
     *                    differently ({@code Pig}, {@code modid.Name}), so see {@link #matchesEntityId}
     * @param includeSelf whether the current entity itself may be included
     */
    @SuppressWarnings("unchecked")
    public MolangArray nearbyEntities(double radius, String filter, boolean includeSelf) {
        final Entity center = entity;

        if (center == null || !(radius > 0)) {
            return MolangArray.EMPTY;
        }

        double clamped = Math.min(radius, MAX_NEARBY_RADIUS);
        final double radiusSqr = clamped * clamped;
        final String wanted = filter == null || filter.isEmpty() ? null : normalizeEntityId(filter);

        List<Entity> found = center.worldObj.getEntitiesWithinAABBExcludingEntity(
            includeSelf ? null : center,
            center.boundingBox.expand(clamped, clamped, clamped),
            new IEntitySelector() {

                @Override
                public boolean isEntityApplicable(Entity candidate) {
                    return candidate != null
                        && candidate.isEntityAlive()
                        && candidate.getDistanceSqToEntity(center) <= radiusSqr
                        && (wanted == null || matchesEntityId(candidate, wanted));
                }
            }
        );

        if (found.isEmpty()) {
            return MolangArray.EMPTY;
        }

        List<Entity> sorted = new ArrayList<>(found);
        sorted.sort(
            (a, b) -> Double.compare(a.getDistanceSqToEntity(center), b.getDistanceSqToEntity(center))
        );
        return MolangArray.of(sorted);
    }

    /**
     * Whether {@code entity} has the given id. 1.6.4 registers entities by name rather than namespaced id, so both
     * sides are compared case-insensitively with the {@code minecraft:} namespace dropped and any other namespace
     * written as {@code modid.}: {@code 'minecraft:pig'} matches {@code Pig}, {@code 'mymod:raptor'} matches
     * {@code mymod.Raptor}. Names that differ from Bedrock's ({@code PigZombie}, {@code LavaSlime}) must be written the
     * 1.6.4 way. Players match {@code 'minecraft:player'}.
     *
     * @param normalizedId an id passed through {@link #normalizeEntityId}
     */
    public static boolean matchesEntityId(Entity entity, String normalizedId) {
        String name = entity instanceof EntityPlayer ? "player" : EntityList.getEntityString(entity);
        return name != null && normalizeEntityId(name).equals(normalizedId);
    }

    public static String normalizeEntityId(String id) {
        String lower = id.toLowerCase(Locale.ROOT);

        if (lower.startsWith("minecraft:")) {
            return lower.substring("minecraft:".length());
        }

        return lower.replace(':', '.');
    }

    // Query functions

    @Override
    public double position(int axis) {
        if (entity == null)
            return 0;

        return axis(lerpX(entity), lerpY(entity), lerpZ(entity), axis);
    }

    @Override
    public double positionDelta(int axis) {
        if (entity == null)
            return 0;

        return axis(entity.motionX, entity.motionY, entity.motionZ, axis);
    }

    @Override
    public double movementDirection(int axis) {
        if (entity == null)
            return 0;

        double length = Math.sqrt(
            entity.motionX * entity.motionX + entity.motionY * entity.motionY + entity.motionZ * entity.motionZ
        );

        return length < 1.0E-7 ? 0 : axis(entity.motionX, entity.motionY, entity.motionZ, axis) / length;
    }

    @Override
    public double hasArmorSlot(int slot) {
        ItemStack stack = armorStack(slot);
        return stack == null ? 0 : 1;
    }

    @Override
    public double armorDamageSlot(int slot) {
        ItemStack stack = armorStack(slot);
        return stack == null ? 0 : stack.getItemDamage();
    }

    private ItemStack armorStack(int slot) {
        if (livingEntity == null || slot < 0 || slot >= ARMOR_SLOTS.length)
            return null;

        return ARMOR_SLOTS[slot].getStack(livingEntity);
    }

    /**
     * 1.6.4 has no offhand, so hand 1 is always empty.
     */
    @Override
    public double isItemEquipped(int hand) {
        if (livingEntity == null || hand == 1)
            return 0;

        return AzEquipmentSlot.MAINHAND.getStack(livingEntity) == null ? 0 : 1;
    }

    /**
     * 1.6.4 keeps a single height map: the height of the highest block that blocks light.
     */
    @Override
    public double heightmap(double x, double z) {
        WorldClient world = Minecraft.getMinecraft().theWorld;

        return world == null ? 0 : world.getHeightValue(Mth.floor(x), Mth.floor(z));
    }

    @Override
    public double aboveTopSolid(double x, double z) {
        WorldClient world = Minecraft.getMinecraft().theWorld;

        return world == null ? 0 : world.getTopSolidOrLiquidBlock(Mth.floor(x), Mth.floor(z));
    }

    /**
     * Distance from the render view entity's eyes, which is where 1.6.4 places the first-person camera.
     */
    @Override
    public double distanceFromCamera() {
        EntityLivingBase view = Minecraft.getMinecraft().renderViewEntity;

        if (entity == null || view == null)
            return 0;

        double dx = lerpX(view) - lerpX(entity);
        double dy = eyeY(view) - lerpY(entity);
        double dz = lerpZ(view) - lerpZ(entity);

        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double axis(double x, double y, double z, int axis) {
        switch (axis) {
            case 0:
                return x;
            case 1:
                return y;
            case 2:
                return z;
            default:
                return 0;
        }
    }
}
