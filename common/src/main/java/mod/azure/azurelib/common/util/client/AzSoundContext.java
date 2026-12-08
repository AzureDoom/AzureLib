package mod.azure.azurelib.common.util.client;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;

@SuppressWarnings("unused")
public record AzSoundContext(
    SoundSource source,
    Vec3 position,
    float volume,
    float pitch,
    SoundInstance.Attenuation attenuation,
    boolean relative
) {

    public AzSoundContext {
        Objects.requireNonNull(source);
        Objects.requireNonNull(position);
        Objects.requireNonNull(attenuation);
        if (!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)) {
            throw new IllegalArgumentException("Sound position must be finite");
        }
        if (!Float.isFinite(volume) || volume < 0.0F) {
            throw new IllegalArgumentException("Sound volume must be finite and non-negative");
        }
        if (!Float.isFinite(pitch) || pitch <= 0.0F) {
            throw new IllegalArgumentException("Sound pitch must be finite and positive");
        }
    }

    public static AzSoundContext spatial(SoundSource source, Vec3 position) {
        return new AzSoundContext(source, position, 1.0F, 1.0F, SoundInstance.Attenuation.LINEAR, false);
    }

    public static AzSoundContext local(SoundSource source) {
        return new AzSoundContext(source, Vec3.ZERO, 1.0F, 1.0F, SoundInstance.Attenuation.NONE, true);
    }

    public AzSoundContext withVolume(float volume) {
        return new AzSoundContext(source, position, volume, pitch, attenuation, relative);
    }

    public AzSoundContext withPitch(float pitch) {
        return new AzSoundContext(source, position, volume, pitch, attenuation, relative);
    }

    public AzSoundContext withAttenuation(SoundInstance.Attenuation attenuation) {
        return new AzSoundContext(source, position, volume, pitch, attenuation, relative);
    }
}
