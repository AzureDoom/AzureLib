package mod.azure.azurelib.util.client;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.animation.controller.keyframe.handler.AzSoundKeyframeHandler;
import mod.azure.azurelib.animation.event.AzSoundKeyframeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

@SuppressWarnings("unused")
public final class AzAnimationSounds {

    private static final Pattern SOUND_ID = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+");

    private static final Set<String> WARNED = new HashSet<>();

    private AzAnimationSounds() {}

    public static <T extends Entity> AzSoundKeyframeHandler<T> entity() {
        return contextual(event -> {
            T entity = event.getAnimatable();
            return entity.world.isRemote && !entity.isDead && !entity.isSilent()
                    ? AzSoundContext.spatial(entity.getSoundCategory(), entity.getPositionVector())
                    : null;
        });
    }

    public static <T extends TileEntity> AzSoundKeyframeHandler<T> blockEntity() {
        return spatial(SoundCategory.BLOCKS, block -> {
            World level = block.getWorld();
            return level.isRemote && !block.isInvalid()
                    ? new Vec3d(block.getPos()).addVector(0.5D, 0.5D, 0.5D)
                    : null;
        });
    }

    public static <T> AzSoundKeyframeHandler<T> spatial(
            SoundCategory source,
            Function<T, Vec3d> positionResolver
    ) {
        return contextual(event -> {
            Vec3d position = positionResolver.apply(event.getAnimatable());
            return position == null ? null : AzSoundContext.spatial(source, position);
        });
    }

    public static <T> AzSoundKeyframeHandler<T> local(SoundCategory source) {
        return contextual(event -> AzSoundContext.local(source));
    }

    public static <T> AzSoundKeyframeHandler<T> contextual(AzSoundContextResolver<T> resolver) {
        return event -> {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft.world == null || minecraft.isGamePaused() || !minecraft.isCallingFromMinecraftThread()) {
                return;
            }

            AzSoundContext context = resolver.resolve(event);
            if (context != null && context.volume() > 0.0F) {
                play(event, context);
            }
        };
    }

    private static void play(AzSoundKeyframeEvent<?> event, AzSoundContext context) {
        Minecraft minecraft = Minecraft.getMinecraft();
        String effect = event.getKeyframeData().getSound();
        Vec3d position = context.position();

        ResourceLocation id = parseSoundId(effect);
        if (id == null) {
            warnOnce(effect, "Invalid animation sound identifier: {}");
            return;
        }

        SoundHandler manager = minecraft.getSoundHandler();
        if (manager.getAccessor(id) == null) {
            warnOnce(effect, "Animation sound is not defined in sounds.json: {}");
            return;
        }

        manager.playSound(
                new PositionedSoundRecord(
                        id,
                        context.source(),
                        context.volume(),
                        context.pitch(),
                        false,
                        0,
                        context.attenuation(),
                        (float) position.x,
                        (float) position.y,
                        (float) position.z
                )
        );
    }

    private static ResourceLocation parseSoundId(String effect) {
        if (effect == null || !SOUND_ID.matcher(effect).matches()) {
            return null;
        }

        return new ResourceLocation(effect);
    }

    private static void warnOnce(String effect, String message) {
        if (WARNED.add(effect)) {
            AzureLib.LOGGER.warn(message, effect);
        }
    }
}
