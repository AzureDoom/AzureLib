package mod.azure.azurelib.hitbox;

import net.minecraftforge.event.EventPriority;
import net.minecraftforge.event.ForgeSubscribe;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

public final class AzHitboxEvents {

    @ForgeSubscribe(priority = EventPriority.HIGH)
    public void onLivingHurt(LivingHurtEvent event) {
        if (!(event.entityLiving instanceof AzHitboxHolder) || event.entityLiving.worldObj.isRemote) {
            return;
        }

        event.ammount = AzHitboxDamageTracker.applyHurt(event.entityLiving, event.source, event.ammount);
    }

    @ForgeSubscribe(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void onLivingHurtFinal(LivingHurtEvent event) {
        if (!(event.entityLiving instanceof AzHitboxHolder) || event.entityLiving.worldObj.isRemote) {
            return;
        }

        AzHitboxDamageTracker.confirmHurt(
            event.entityLiving,
            event.source,
            event.isCanceled() ? 0 : event.ammount
        );
    }

    @ForgeSubscribe(priority = EventPriority.HIGH)
    public void onEntityInteract(EntityInteractEvent event) {
        if (AzHitboxInteractions.interact(event.entityPlayer, event.target)) {
            event.setCanceled(true);
        }
    }
}
