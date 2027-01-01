package mod.azure.azurelib.util.client;

import cpw.mods.fml.common.ObfuscationReflectionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPool;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.animation.controller.keyframe.handler.AzSoundKeyframeHandler;
import mod.azure.azurelib.animation.event.AzSoundKeyframeEvent;

@SuppressWarnings("unused")
public final class AzAnimationSounds {

    private static final Pattern SOUND_ID = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+");

    private static final Set<String> WARNED = new HashSet<>();

    private static final String[] SOUND_POOL = { "field_77379_b", "soundPoolSounds" };

    @Nullable
    private static SoundPool soundPool;

    @Nullable
    private static Thread clientThread;

    private AzAnimationSounds() {}

    public static void bindClientThread() {
        clientThread = Thread.currentThread();
    }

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
            if (minecraft.theWorld == null || ClientUtils.isGamePaused() || Thread.currentThread() != clientThread) {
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

        if (effect == null || !SOUND_ID.matcher(effect).matches()) {
            warnOnce(effect, "Invalid animation sound identifier: {}");
            return;
        }

        String name = effect.startsWith("minecraft:") ? effect.substring("minecraft:".length()) : effect;

        if (!isRegistered(minecraft.sndManager, name)) {
            warnOnce(effect, "Animation sound was not registered with SoundManager#addSound: {}");
            return;
        }

        if (context.relative() || context.attenuation() == AzSoundContext.Attenuation.NONE) {
            minecraft.sndManager.playSoundFX(name, context.volume(), context.pitch());
            return;
        }

        minecraft.sndManager.playSound(
            name,
            (float) position.xCoord,
            (float) position.yCoord,
            (float) position.zCoord,
            context.volume(),
            context.pitch()
        );
    }

    private static boolean isRegistered(SoundManager manager, String name) {
        try {
            if (soundPool == null) {
                soundPool = ObfuscationReflectionHelper.getPrivateValue(SoundManager.class, manager, SOUND_POOL);
            }

            return soundPool == null || soundPool.getRandomSoundFromSoundPool(name) != null;
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static void warnOnce(String effect, String message) {
        if (WARNED.add(effect)) {
            AzureLib.LOGGER.warn(message, effect);
        }
    }
}
