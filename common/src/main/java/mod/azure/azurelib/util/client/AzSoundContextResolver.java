package mod.azure.azurelib.util.client;

import org.jetbrains.annotations.Nullable;

import mod.azure.azurelib.animation.event.AzSoundKeyframeEvent;

@FunctionalInterface
public interface AzSoundContextResolver<T> {

    @Nullable
    AzSoundContext resolve(AzSoundKeyframeEvent<T> event);
}
