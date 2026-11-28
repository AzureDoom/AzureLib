package mod.azure.azurelib.common.hitbox;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public interface AzHitboxHolder {

    AzHitboxSet getHitboxSet();

    default float onHitboxHit(AzHitboxHit hit, DamageSource source, float amount) {
        return amount * hit.hitbox().damageMultiplier();
    }

    default void onHitboxDamaged(AzHitboxHit hit, DamageSource source, float amount) {}

    default InteractionResult onHitboxInteract(AzHitboxHit hit, Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    default boolean isHitboxEnabled(AzHitbox hitbox) {
        return true;
    }

    default boolean canCollideWithHitbox(AzHitbox hitbox, Entity entity) {
        return true;
    }

    default boolean shouldRotateHitboxRiders(AzHitbox hitbox) {
        return true;
    }
}
