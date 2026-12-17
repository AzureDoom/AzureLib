package mod.azure.azurelib.util.client;

import mod.azure.azurelib.animation.event.AzSoundKeyframeEvent;

@FunctionalInterface
public interface AzSoundContextResolver<T> {

    AzSoundContext resolve(AzSoundKeyframeEvent<T> event);
}
