package mod.azure.azurelib.network;

import mod.azure.azurelib.util.AzIdentifier;

import net.minecraft.entity.player.EntityPlayerMP;

public interface AzServerboundPacket {

    AzIdentifier id();

    void write(AzByteBuf buf);

    void handleServer(EntityPlayerMP sender);
}
