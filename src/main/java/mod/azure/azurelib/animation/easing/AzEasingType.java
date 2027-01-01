package mod.azure.azurelib.animation.easing;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import javax.annotation.Nullable;

import mod.azure.azurelib.animation.controller.keyframe.AzAnimationPoint;
import mod.azure.azurelib.animation.controller.keyframe.AzKeyframe;
import mod.azure.azurelib.core.utils.Interpolations;
import mod.azure.azurelib.network.AzByteBuf;
import mod.azure.azurelib.util.function.Double2DoubleFunction;

public abstract class AzEasingType {

    public abstract String name();

    public abstract Double2DoubleFunction buildTransformer(Double value);

    public static final Function<AzByteBuf, AzEasingType> DECODER = buf -> Objects.requireNonNull(
        AzEasingTypeRegistry.getOrNull(buf.readString(32767))
    );

    public static final BiConsumer<AzByteBuf, AzEasingType> ENCODER = (buf, val) -> buf.writeString(val.name());

    public double apply(AzAnimationPoint animationPoint) {
        Double easingVariable = null;
        AzKeyframe<?> keyframe = animationPoint.keyframe();

        if (keyframe != null && !keyframe.easingArgs().isEmpty())
            easingVariable = keyframe.easingArgs().get(0).get();

        return apply(animationPoint, easingVariable, animationPoint.currentTick() / animationPoint.transitionLength());
    }

    public double apply(AzAnimationPoint animationPoint, Double easingValue, double lerpValue) {
        if (animationPoint.currentTick() >= animationPoint.transitionLength())
            return (float) animationPoint.animationEndValue();

        return Interpolations.lerp(
            animationPoint.animationStartValue(),
            animationPoint.animationEndValue(),
            buildTransformer(easingValue).get(lerpValue)
        );
    }

    /**
     * Resolves, ahead of time, the curve this type would build for {@code keyframe}, so it can be baked when the
     * animation loads instead of being looked up every frame.
     * <p>
     * Return {@code null} when the curve can't be known in advance (for example, when it depends on a Molang
     * expression) or when this type doesn't work through a single curve. That is the default, and simply means the
     * curve is resolved at playback time as before. A non-null result must be exactly what this type would use for that
     * keyframe at playback.
     * </p>
     *
     * @param keyframe a keyframe whose easing type is this type
     */
    @Nullable
    public Double2DoubleFunction resolveTransformer(AzKeyframe<?> keyframe) {
        return null;
    }

    public boolean usesKeyframeData() {
        return false;
    }
}
