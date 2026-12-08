package mod.azure.azurelib.util.client;

import mod.azure.azurelib.animation.event.AzSoundKeyframeEvent;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface AzSoundContextResolver<T> {

    @Nullable
    AzSoundContext resolve(AzSoundKeyframeEvent<T> event);
}
