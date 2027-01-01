package mod.azure.azurelib.platform.services;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.function.Function;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.network.AbstractPacket;
import mod.azure.azurelib.network.AzByteBuf;
import mod.azure.azurelib.network.AzServerboundPacket;
import mod.azure.azurelib.util.math.BlockPos;
import mod.azure.azurelib.util.AzIdentifier;

public interface AzureLibNetwork {

    AzIdentifier AZ_BLOCKENTITY_DISPATCH_COMMAND_SYNC_PACKET_ID = AzureLib.modIdentifier(
        "az_blockentity_dispatch_command_sync"
    );

    AzIdentifier AZ_ENTITY_DISPATCH_COMMAND_SYNC_PACKET_ID = AzureLib.modIdentifier(
        "az_entity_dispatch_command_sync"
    );

    AzIdentifier AZ_ITEM_STACK_DISPATCH_COMMAND_SYNC_PACKET_ID = AzureLib.modIdentifier(
        "az_item_stack_dispatch_command_sync"
    );

    AzIdentifier AZ_HITBOX_POSE_PACKET_ID = AzureLib.modIdentifier("az_hitbox_pose");

    AzIdentifier AZ_HITBOX_ATTACK_PACKET_ID = AzureLib.modIdentifier("az_hitbox_attack");

    AzIdentifier AZ_HITBOX_INTERACT_PACKET_ID = AzureLib.modIdentifier("az_hitbox_interact");

    /**
     * Used to register packets that the server sends
     **/
    void registerClientReceiverPackets();

    void sendToTrackingEntityAndSelf(AbstractPacket packet, Entity entityToTrack);

    void sendToEntitiesTrackingChunk(AbstractPacket packet, World level, BlockPos blockPos);

    <P extends AzServerboundPacket> void registerServerbound(
        AzIdentifier id,
        Class<P> type,
        Function<AzByteBuf, P> decoder
    );

    void sendToServer(AzServerboundPacket packet);

    interface IPacketCallback {

        void onReadyToSend(AbstractPacket packetToSend);
    }
}
