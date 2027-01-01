package mod.azure.azurelib.animation;

import java.util.Optional;

public final class AzAnimatorAccessor {

    private AzAnimatorAccessor() {
        throw new UnsupportedOperationException();
    }

    @SuppressWarnings("unchecked")
    public static <K, T> AzAnimatorHolder<K, T> cast(T target) {
        return (AzAnimatorHolder<K, T>) target;
    }

    public static <K, T> AzAnimator<K, T> getOrNull(T target) {
        return AzAnimatorAccessor.<K, T>cast(target).getAnimatorOrNull();
    }

    public static <K, T> Optional<AzAnimator<K, T>> get(T target) {
        return Optional.ofNullable(AzAnimatorAccessor.<K, T>getOrNull(target));
    }
}
