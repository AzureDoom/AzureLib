package mod.azure.azurelib.util.client;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.animation.controller.keyframe.handler.AzSoundKeyframeHandler;
import mod.azure.azurelib.animation.event.AzSoundKeyframeEvent;
import mod.azure.azurelib.platform.mc.Mc;
import mod.azure.azurelib.platform.mc.McClient;
import mod.azure.azurelib.util.math.Vec3;

@SuppressWarnings("unused")
public final class AzAnimationSounds {

    private static final Pattern SOUND_ID = Pattern.compile(
            "(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+"
    );

    private static final Set<String> WARNED = new HashSet<>();

    private AzAnimationSounds() {}

    public static <T extends Entity> AzSoundKeyframeHandler<T> entity() {
        return contextual(event -> {
            T entity = event.getAnimatable();

            World world = Mc.world(entity);

            return world != null
                    && world == McClient.world()
                    && Mc.isAlive(entity)
                    ? AzSoundContext.spatial(
                    new Vec3(Mc.x(entity), Mc.y(entity), Mc.z(entity))
            )
                    : null;
        });
    }

    public static <T extends BlockEntity> AzSoundKeyframeHandler<T> blockEntity() {
        return spatial(block -> {
            World level = Mc.world(block);
            int x = Mc.x(block);
            int y = Mc.y(block);
            int z = Mc.z(block);

            return level != null
                    && level == McClient.world()
                    && Mc.blockEntity(level, x, y, z) == block
                    ? new Vec3(
                    x + 0.5D,
                    y + 0.5D,
                    z + 0.5D
            )
                    : null;
        });
    }

    public static <T> AzSoundKeyframeHandler<T> spatial(
            Function<T, Vec3> positionResolver
    ) {
        return contextual(event -> {
            Vec3 position = positionResolver.apply(
                    event.getAnimatable()
            );

            return position == null
                    ? null
                    : AzSoundContext.spatial(position);
        });
    }

    public static <T> AzSoundKeyframeHandler<T> local() {
        return contextual(event -> AzSoundContext.local());
    }

    public static <T> AzSoundKeyframeHandler<T> contextual(
            AzSoundContextResolver<T> resolver
    ) {
        return event -> {
            Minecraft minecraft = McClient.mc();

            if (
                    minecraft == null
                            || minecraft.world == null
                            || minecraft.player == null
                            || minecraft.soundEngine == null
                            || McClient.isPaused()
            ) {
                return;
            }

            AzSoundContext context = resolver.resolve(event);

            if (context != null && context.volume() > 0.0F) {
                play(minecraft, event, context);
            }
        };
    }

    private static void play(
            Minecraft minecraft,
            AzSoundKeyframeEvent<?> event,
            AzSoundContext context
    ) {
        String effect = event.getKeyframeData().getSound();
        String id = parseSoundId(effect);

        if (id == null) {
            warnOnce(effect);
            return;
        }

        if (
                context.relative()
                        || context.attenuation() == AzSoundContext.AttenuationType.NONE
        ) {
            minecraft.soundEngine.play(
                    id,
                    context.volume(),
                    context.pitch()
            );
        } else {
            Vec3 position = context.position();

            minecraft.world.playSound(
                    position.x,
                    position.y,
                    position.z,
                    id,
                    context.volume(),
                    context.pitch()
            );
        }
    }

    private static String parseSoundId(String effect) {
        if (effect == null || !SOUND_ID.matcher(effect).matches()) {
            return null;
        }

        String id = effect.replace('/', '.');

        if (id.startsWith("minecraft:")) {
            id = id.substring("minecraft:".length());
        }

        return id.replace(':', '.');
    }

    private static void warnOnce(String effect) {
        if (WARNED.add(effect)) {
            AzureLib.LOGGER.warn("Invalid animation sound identifier: {}", effect);
        }
    }
}
