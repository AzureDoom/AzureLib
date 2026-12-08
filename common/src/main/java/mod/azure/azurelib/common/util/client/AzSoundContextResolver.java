package mod.azure.azurelib.common.util.client;

import org.jetbrains.annotations.Nullable;

import mod.azure.azurelib.common.animation.event.AzSoundKeyframeEvent;

@FunctionalInterface
public interface AzSoundContextResolver<T> {

    @Nullable
    AzSoundContext resolve(AzSoundKeyframeEvent<T> event);
}
