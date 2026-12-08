package mod.azure.azurelib.util.client;

import net.minecraft.client.audio.ISound;
import net.minecraft.util.Vec3;

import java.util.Objects;

@SuppressWarnings("unused")
public final class AzSoundContext {

    private final Vec3 position;

    private final float volume;

    private final float pitch;

    private final ISound.AttenuationType attenuation;

    private final boolean relative;

    public AzSoundContext(
        Vec3 position,
        float volume,
        float pitch,
        ISound.AttenuationType attenuation,
        boolean relative
    ) {
        Objects.requireNonNull(position);
        this.position = Vec3.createVectorHelper(position.xCoord, position.yCoord, position.zCoord);
        this.attenuation = Objects.requireNonNull(attenuation);

        if (
            !Double.isFinite(position.xCoord)
                || !Double.isFinite(position.yCoord)
                || !Double.isFinite(position.zCoord)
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

    public Vec3 position() {
        return Vec3.createVectorHelper(position.xCoord, position.yCoord, position.zCoord);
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
        Vec3 position
    ) {
        return new AzSoundContext(
            position,
            1.0F,
            1.0F,
            ISound.AttenuationType.LINEAR,
            false
        );
    }

    public static AzSoundContext local() {
        return new AzSoundContext(
            Vec3.createVectorHelper(0.0D, 0.0D, 0.0D),
            1.0F,
            1.0F,
            ISound.AttenuationType.NONE,
            true
        );
    }

    public AzSoundContext withVolume(float volume) {
        return new AzSoundContext(
            position,
            volume,
            pitch,
            attenuation,
            relative
        );
    }

    public AzSoundContext withPitch(float pitch) {
        return new AzSoundContext(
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

        return Double.compare(position.xCoord, other.position.xCoord) == 0
            && Double.compare(position.yCoord, other.position.yCoord) == 0
            && Double.compare(position.zCoord, other.position.zCoord) == 0
            && Float.compare(volume, other.volume) == 0
            && Float.compare(pitch, other.pitch) == 0
            && attenuation == other.attenuation
            && relative == other.relative;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            position.xCoord,
            position.yCoord,
            position.zCoord,
            volume,
            pitch,
            attenuation,
            relative
        );
    }

    @Override
    public String toString() {
        return "AzSoundContext[position=" + position
            + ", volume=" + volume
            + ", pitch=" + pitch
            + ", attenuation=" + attenuation
            + ", relative=" + relative + "]";
    }
}
