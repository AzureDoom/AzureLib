package mod.azure.azurelib.network;

import mod.azure.azurelib.util.AzIdentifier;


public abstract class AbstractPacket {

    public abstract void encode(AzByteBuf buf);

    /** Runs on the client thread. */
    public abstract void handle();

    public abstract AzIdentifier getPacketID();
}
