package mod.azure.azurelib.util.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.animation.controller.keyframe.handler.AzSoundKeyframeHandler;
import mod.azure.azurelib.animation.event.AzSoundKeyframeEvent;

@SuppressWarnings("unused")
public final class AzAnimationSounds {

    private static final Pattern SOUND_ID = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+");

    private static final Set<String> WARNED = new HashSet<>();

    private AzAnimationSounds() {}

    public static <T extends Entity> AzSoundKeyframeHandler<T> entity() {
        return contextual(event -> {
            T entity = event.getAnimatable();
            return entity.worldObj != null && entity.worldObj.isRemote && !entity.isDead
                ? AzSoundContext.spatial(Vec3.createVectorHelper(entity.posX, entity.posY, entity.posZ))
                : null;
        });
    }

    public static <T extends TileEntity> AzSoundKeyframeHandler<T> blockEntity() {
        return spatial(block -> {
            World level = block.getWorldObj();
            return level != null && level.isRemote && !block.isInvalid()
                ? Vec3.createVectorHelper(block.xCoord + 0.5D, block.yCoord + 0.5D, block.zCoord + 0.5D)
                : null;
        });
    }

    public static <T> AzSoundKeyframeHandler<T> spatial(
        Function<T, Vec3> positionResolver
    ) {
        return contextual(event -> {
            Vec3 position = positionResolver.apply(event.getAnimatable());
            return position == null ? null : AzSoundContext.spatial(position);
        });
    }

    public static <T> AzSoundKeyframeHandler<T> local() {
        return contextual(event -> AzSoundContext.local());
    }

    public static <T> AzSoundKeyframeHandler<T> contextual(AzSoundContextResolver<T> resolver) {
        return event -> {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft.theWorld == null || minecraft.isGamePaused() || !minecraft.func_152345_ab()) {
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
        Vec3 position = context.position();

        ResourceLocation id = parseSoundId(effect);
        if (id == null) {
            warnOnce(effect, "Invalid animation sound identifier: {}");
            return;
        }

        SoundHandler manager = minecraft.getSoundHandler();
        if (manager.getSound(id) == null) {
            warnOnce(effect, "Animation sound is not defined in sounds.json: {}");
            return;
        }

        manager.playSound(
            new PositionedSoundRecord(
                id,
                context.volume(),
                context.pitch(),
                (float) position.xCoord,
                (float) position.yCoord,
                (float) position.zCoord
            ) {

                @Override
                public ISound.AttenuationType getAttenuationType() {
                    return context.attenuation();
                }
            }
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
