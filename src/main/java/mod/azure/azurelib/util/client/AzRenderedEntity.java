package mod.azure.azurelib.util.client;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;

import javax.annotation.Nullable;

public final class AzRenderedEntity {

    @Nullable
    private static MobEntity holder;

    private AzRenderedEntity() {
        throw new UnsupportedOperationException();
    }

    @Nullable
    public static MobEntity holder() {
        return holder;
    }

    public static void set(@Nullable Entity entity) {
        holder = entity instanceof MobEntity ? (MobEntity) entity : null;
    }
}
