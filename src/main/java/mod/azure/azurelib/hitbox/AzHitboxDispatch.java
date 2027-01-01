package mod.azure.azurelib.hitbox;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

public final class AzHitboxDispatch {

    private AzHitboxDispatch() {
        throw new UnsupportedOperationException();
    }

    public static float defaultHit(AzHitboxHit hit, float amount) {
        return amount * hit.hitbox().damageMultiplier();
    }

    public static float hit(AzHitboxHolder holder, AzHitboxHit hit, DamageSource source, float amount) {
        return holder instanceof AzHitboxCallbacks
            ? ((AzHitboxCallbacks) holder).onHitboxHit(hit, source, amount)
            : defaultHit(hit, amount);
    }

    public static void damaged(AzHitboxHolder holder, AzHitboxHit hit, DamageSource source, float amount) {
        if (holder instanceof AzHitboxCallbacks) {
            ((AzHitboxCallbacks) holder).onHitboxDamaged(hit, source, amount);
        }
    }

    public static boolean interact(AzHitboxHolder holder, AzHitboxHit hit, EntityPlayer player) {
        return holder instanceof AzHitboxCallbacks && ((AzHitboxCallbacks) holder).onHitboxInteract(hit, player);
    }

    public static boolean isEnabled(AzHitboxHolder holder, AzHitbox hitbox) {
        return !(holder instanceof AzHitboxCallbacks) || ((AzHitboxCallbacks) holder).isHitboxEnabled(hitbox);
    }

    public static boolean canCollide(AzHitboxHolder holder, AzHitbox hitbox, Entity entity) {
        return !(holder instanceof AzHitboxCallbacks)
            || ((AzHitboxCallbacks) holder).canCollideWithHitbox(hitbox, entity);
    }

    public static boolean shouldRotateRiders(AzHitboxHolder holder, AzHitbox hitbox) {
        return !(holder instanceof AzHitboxCallbacks)
            || ((AzHitboxCallbacks) holder).shouldRotateHitboxRiders(hitbox);
    }
}
