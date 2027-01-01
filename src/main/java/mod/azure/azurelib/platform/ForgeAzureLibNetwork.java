package mod.azure.azurelib.platform;

import cpw.mods.fml.common.network.IPacketHandler;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.PacketDispatcher;
import cpw.mods.fml.common.network.Player;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.INetworkManager;
import net.minecraft.network.packet.Packet250CustomPayload;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.network.AbstractPacket;
import mod.azure.azurelib.network.AzByteBuf;
import mod.azure.azurelib.network.AzServerboundPacket;
import mod.azure.azurelib.network.packet.AzBlockEntityDispatchCommandPacket;
import mod.azure.azurelib.network.packet.AzEntityDispatchCommandPacket;
import mod.azure.azurelib.network.packet.AzItemStackDispatchCommandPacket;
import mod.azure.azurelib.platform.services.AzureLibNetwork;
import mod.azure.azurelib.util.math.BlockPos;
import mod.azure.azurelib.util.AzIdentifier;

public class ForgeAzureLibNetwork implements AzureLibNetwork {

    private static final String CHANNEL = AzureLib.MOD_ID;

    private static final List<Function<AzByteBuf, ? extends AbstractPacket>> DECODERS = new ArrayList<>();

    private static final Map<AzIdentifier, Integer> IDS = new HashMap<>();

    private static final List<Function<AzByteBuf, ? extends AzServerboundPacket>> SERVERBOUND_DECODERS =
        new ArrayList<>();

    private static final Map<AzIdentifier, Integer> SERVERBOUND_IDS = new HashMap<>();

    public static double trackingRange = 128.0D;

    private boolean registered;

    private boolean serverboundRegistered;

    private static void registerPacket(AzIdentifier id, Function<AzByteBuf, ? extends AbstractPacket> decoder) {
        IDS.put(id, DECODERS.size());
        DECODERS.add(decoder);
    }

    @Override
    public void registerClientReceiverPackets() {
        if (registered) {
            return;
        }

        registered = true;
        registerPacket(
            AzureLibNetwork.AZ_BLOCKENTITY_DISPATCH_COMMAND_SYNC_PACKET_ID,
            AzBlockEntityDispatchCommandPacket::receive
        );
        registerPacket(
            AzureLibNetwork.AZ_ENTITY_DISPATCH_COMMAND_SYNC_PACKET_ID,
            AzEntityDispatchCommandPacket::receive
        );
        registerPacket(
            AzureLibNetwork.AZ_ITEM_STACK_DISPATCH_COMMAND_SYNC_PACKET_ID,
            AzItemStackDispatchCommandPacket::receive
        );

        NetworkRegistry.instance().registerChannel(new ClientboundHandler(), CHANNEL, Side.CLIENT);
    }

    @Override
    public void sendToTrackingEntityAndSelf(AbstractPacket packet, Entity entityToTrack) {
        PacketDispatcher.sendPacketToAllAround(
            entityToTrack.posX,
            entityToTrack.posY,
            entityToTrack.posZ,
            trackingRange,
            entityToTrack.dimension,
            clientbound(packet)
        );
    }

    @Override
    public void sendToEntitiesTrackingChunk(AbstractPacket packet, World level, BlockPos blockPos) {
        PacketDispatcher.sendPacketToAllAround(
            blockPos.getX() + 0.5D,
            blockPos.getY() + 0.5D,
            blockPos.getZ() + 0.5D,
            trackingRange,
            level.provider.dimensionId,
            clientbound(packet)
        );
    }

    @Override
    public <P extends AzServerboundPacket> void registerServerbound(
        AzIdentifier id,
        Class<P> type,
        Function<AzByteBuf, P> decoder
    ) {
        if (SERVERBOUND_IDS.containsKey(id)) {
            return;
        }

        SERVERBOUND_IDS.put(id, SERVERBOUND_DECODERS.size());
        SERVERBOUND_DECODERS.add(decoder);

        if (!serverboundRegistered) {
            serverboundRegistered = true;
            NetworkRegistry.instance().registerChannel(new ServerboundHandler(), CHANNEL, Side.SERVER);
        }
    }

    @Override
    public void sendToServer(AzServerboundPacket packet) {
        Integer id = SERVERBOUND_IDS.get(packet.id());

        if (id == null) {
            throw new IllegalStateException("Unregistered AzureLib serverbound packet " + packet.id());
        }

        AzByteBuf buffer = new AzByteBuf();
        buffer.writeByte(id);
        packet.write(buffer);
        PacketDispatcher.sendPacketToServer(PacketDispatcher.getPacket(CHANNEL, buffer.toByteArray()));
    }

    private static Packet250CustomPayload clientbound(AbstractPacket packet) {
        Integer id = IDS.get(packet.getPacketID());

        if (id == null) {
            throw new IllegalStateException("Unregistered AzureLib packet " + packet.getPacketID());
        }

        AzByteBuf buffer = new AzByteBuf();
        buffer.writeByte(id);
        packet.encode(buffer);
        return PacketDispatcher.getPacket(CHANNEL, buffer.toByteArray());
    }

    private static final class ClientboundHandler implements IPacketHandler {

        @Override
        public void onPacketData(INetworkManager manager, Packet250CustomPayload packet, Player player) {
            AzByteBuf buffer = new AzByteBuf(packet.data);
            int id = buffer.readUnsignedByte();

            if (id >= DECODERS.size()) {
                throw new IllegalStateException("Unknown AzureLib packet id " + id);
            }

            DECODERS.get(id).apply(buffer).handle();
        }
    }

    private static final class ServerboundHandler implements IPacketHandler {

        @Override
        public void onPacketData(INetworkManager manager, Packet250CustomPayload packet, Player player) {
            if (!(player instanceof EntityPlayerMP)) {
                return;
            }

            AzByteBuf buffer = new AzByteBuf(packet.data);
            int id = buffer.readUnsignedByte();

            if (id >= SERVERBOUND_DECODERS.size()) {
                throw new IllegalStateException("Unknown AzureLib serverbound packet id " + id);
            }

            SERVERBOUND_DECODERS.get(id).apply(buffer).handleServer((EntityPlayerMP) player);
        }
    }
}
