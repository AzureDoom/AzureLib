package mod.azure.azurelib.hitbox;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

public interface AzHitboxCallbacks extends AzHitboxHolder {

    float onHitboxHit(AzHitboxHit hit, DamageSource source, float amount);

    void onHitboxDamaged(AzHitboxHit hit, DamageSource source, float amount);

    boolean onHitboxInteract(AzHitboxHit hit, EntityPlayer player);

    boolean isHitboxEnabled(AzHitbox hitbox);

    boolean canCollideWithHitbox(AzHitbox hitbox, Entity entity);

    boolean shouldRotateHitboxRiders(AzHitbox hitbox);
}
