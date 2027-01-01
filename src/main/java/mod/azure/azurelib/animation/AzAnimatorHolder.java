package mod.azure.azurelib.animation;

import javax.annotation.Nullable;

public interface AzAnimatorHolder<K, T> {

    @Nullable
    AzAnimator<K, T> getAnimatorOrNull();

    void setAnimator(@Nullable AzAnimator<K, T> animator);
}
