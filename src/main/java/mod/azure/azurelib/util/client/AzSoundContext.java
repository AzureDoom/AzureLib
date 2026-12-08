package mod.azure.azurelib.util.client;

import net.minecraft.client.audio.ISound;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

import java.util.Objects;

@SuppressWarnings("unused")
public final class AzSoundContext {

    private final SoundCategory source;

    private final Vec3d position;

    private final float volume;

    private final float pitch;

    private final ISound.AttenuationType attenuation;

    private final boolean relative;

    public AzSoundContext(
        SoundCategory source,
        Vec3d position,
        float volume,
        float pitch,
        ISound.AttenuationType attenuation,
        boolean relative
    ) {
        this.source = Objects.requireNonNull(source);
        this.position = Objects.requireNonNull(position);
        this.attenuation = Objects.requireNonNull(attenuation);

        if (
            !Double.isFinite(position.x)
                || !Double.isFinite(position.y)
                || !Double.isFinite(position.z)
        ) {
            throw new IllegalArgumentException(
                "Sound position must be finite"
            );
        }

        if (!Float.isFinite(volume) || volume < 0.0F) {
            throw new IllegalArgumentException(
                "Sound volume must be finite and non-negative"
            );
        }

        if (!Float.isFinite(pitch) || pitch <= 0.0F) {
            throw new IllegalArgumentException(
                "Sound pitch must be finite and positive"
            );
        }

        this.volume = volume;
        this.pitch = pitch;
        this.relative = relative;
    }

    public SoundCategory source() {
        return source;
    }

    public Vec3d position() {
        return position;
    }

    public float volume() {
        return volume;
    }

    public float pitch() {
        return pitch;
    }

    public ISound.AttenuationType attenuation() {
        return attenuation;
    }

    public boolean relative() {
        return relative;
    }

    public static AzSoundContext spatial(
        SoundCategory source,
        Vec3d position
    ) {
        return new AzSoundContext(
            source,
            position,
            1.0F,
            1.0F,
            ISound.AttenuationType.LINEAR,
            false
        );
    }

    public static AzSoundContext local(SoundCategory source) {
        return new AzSoundContext(
            source,
            Vec3d.ZERO,
            1.0F,
            1.0F,
            ISound.AttenuationType.NONE,
            true
        );
    }

    public AzSoundContext withVolume(float volume) {
        return new AzSoundContext(
            source,
            position,
            volume,
            pitch,
            attenuation,
            relative
        );
    }

    public AzSoundContext withPitch(float pitch) {
        return new AzSoundContext(
            source,
            position,
            volume,
            pitch,
            attenuation,
            relative
        );
    }

    public AzSoundContext withAttenuation(
        ISound.AttenuationType attenuation
    ) {
        return new AzSoundContext(
            source,
            position,
            volume,
            pitch,
            attenuation,
            relative
        );
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof AzSoundContext)) {
            return false;
        }

        AzSoundContext other = (AzSoundContext) obj;

        return source == other.source
            && position.equals(other.position)
            && Float.compare(volume, other.volume) == 0
            && Float.compare(pitch, other.pitch) == 0
            && attenuation == other.attenuation
            && relative == other.relative;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            source,
            position,
            volume,
            pitch,
            attenuation,
            relative
        );
    }

    @Override
    public String toString() {
        return "AzSoundContext[source=" + source
            + ", position=" + position
            + ", volume=" + volume
            + ", pitch=" + pitch
            + ", attenuation=" + attenuation
            + ", relative=" + relative + "]";
    }
}
