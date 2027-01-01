package mod.azure.azurelib.animation.dispatch.command.action;


import mod.azure.azurelib.animation.AzAnimator;
import mod.azure.azurelib.animation.dispatch.AzDispatchSide;
import mod.azure.azurelib.animation.dispatch.command.action.codec.AzActionCodec;
import mod.azure.azurelib.network.AzByteBuf;
import mod.azure.azurelib.util.AzIdentifier;

/**
 * The AzAction interface serves as a base contract for defining actions that can be dispatched within the animation
 * system. It provides methods for handling an action and retrieving its unique resource location identifier.
 * Implementations of this interface encapsulate specific animation-related behaviors, allowing for the modification or
 * control of animation states or properties within an {@link AzAnimator}.
 */
public abstract class AzAction {

    /**
     * Decodes an AzAction from a {@link AzByteBuf}. Delegates to {@link AzActionCodec#decode(AzByteBuf)} for decoding
     * logic.
     */
    public static AzAction decode(AzByteBuf byteBuf) {
        return new AzActionCodec().decode(byteBuf);
    }

    /**
     * Encodes this AzAction into a {@link AzByteBuf}. Delegates to {@link AzActionCodec#encode(AzByteBuf, AzAction)}
     * for encoding logic.
     */
    public void encode(AzByteBuf byteBuf) {
        new AzActionCodec().encode(byteBuf, this);
    }

    public abstract void handle(AzDispatchSide originSide, AzAnimator<?, ?> animator);

    public abstract AzIdentifier getResourceLocation();
}
