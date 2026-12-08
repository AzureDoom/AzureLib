package mod.azure.azurelib.common.util.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.common.animation.controller.keyframe.handler.AzSoundKeyframeHandler;
import mod.azure.azurelib.common.animation.event.AzSoundKeyframeEvent;

@SuppressWarnings("unused")
public final class AzAnimationSounds {

    private static final Set<String> WARNED = new HashSet<>();

    private AzAnimationSounds() {}

    public static <T extends Entity> AzSoundKeyframeHandler<T> entity() {
        return contextual(event -> {
            var entity = event.getAnimatable();
            return entity.level().isClientSide && !entity.isRemoved() && !entity.isSilent()
                ? AzSoundContext.spatial(entity.getSoundSource(), entity.position())
                : null;
        });
    }

    public static <T extends BlockEntity> AzSoundKeyframeHandler<T> blockEntity() {
        return spatial(SoundSource.BLOCKS, block -> {
            var level = block.getLevel();
            return level != null && level.isClientSide && !block.isRemoved()
                ? Vec3.atCenterOf(block.getBlockPos())
                : null;
        });
    }

    public static <T> AzSoundKeyframeHandler<T> spatial(
        SoundSource source,
        Function<T, Vec3> positionResolver
    ) {
        return contextual(event -> {
            var position = positionResolver.apply(event.getAnimatable());
            return position == null ? null : AzSoundContext.spatial(source, position);
        });
    }

    public static <T> AzSoundKeyframeHandler<T> local(SoundSource source) {
        return contextual(event -> AzSoundContext.local(source));
    }

    public static <T> AzSoundKeyframeHandler<T> contextual(AzSoundContextResolver<T> resolver) {
        return event -> {
            var minecraft = Minecraft.getInstance();
            if (minecraft.level == null || minecraft.isPaused() || !minecraft.isSameThread()) {
                return;
            }

            var context = resolver.resolve(event);
            if (context != null && context.volume() > 0.0F) {
                play(event, context);
            }
        };
    }

    private static void play(AzSoundKeyframeEvent<?> event, AzSoundContext context) {
        var minecraft = Minecraft.getInstance();
        var effect = event.getKeyframeData().getSound();
        var position = context.position();

        var id = ResourceLocation.tryParse(effect);
        if (id == null || effect.isBlank()) {
            warnOnce(effect, "Invalid animation sound identifier: {}");
            return;
        }

        var manager = minecraft.getSoundManager();
        if (manager.getSoundEvent(id) == null) {
            warnOnce(effect, "Animation sound is not defined in sounds.json: {}");
            return;
        }

        manager.play(
            new SimpleSoundInstance(
                id,
                context.source(),
                context.volume(),
                context.pitch(),
                RandomSource.create(),
                false,
                0,
                context.attenuation(),
                position.x,
                position.y,
                position.z,
                context.relative()
            )
        );
    }

    private static void warnOnce(String effect, String message) {
        if (WARNED.add(effect)) {
            AzureLib.LOGGER.warn(message, effect);
        }
    }
}
