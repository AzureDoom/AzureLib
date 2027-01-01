package mod.azure.azurelib.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.world.World;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;
import net.ornithemc.osl.networking.api.PacketBuffer;
import net.ornithemc.osl.networking.api.PacketPayload;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.network.AbstractPacket;
import mod.azure.azurelib.network.AzByteBuf;
import mod.azure.azurelib.network.AzServerboundPacket;
import mod.azure.azurelib.network.AzServerboundPackets;
import mod.azure.azurelib.network.ByteBuf;
import mod.azure.azurelib.network.packet.AzBlockEntityDispatchCommandPacket;
import mod.azure.azurelib.network.packet.AzEntityDispatchCommandPacket;
import mod.azure.azurelib.network.packet.AzItemStackDispatchCommandPacket;
import mod.azure.azurelib.platform.mc.Mc;
import mod.azure.azurelib.platform.services.AzureLibNetwork;
import mod.azure.azurelib.util.ResourceLocation;
import mod.azure.azurelib.util.math.BlockPos;

/**
 * Alpha networking through OSL's Networking API.
 * <p>
 * Every AzureLib server-to-client packet travels as a single {@link RawPayload} on the {@code azurelib:packet} channel.
 * The payload holds a one-byte AzureLib packet id followed by the packet's own encoding, so AzureLib's packet classes
 * don't depend on OSL at all; this is the only class that touches OSL networking.
 * <p>
 * Alpha single player has no integrated server: the client runs the world itself. When the "server side" of a dispatch
 * is that local world, packets are encoded and decoded in place and handled immediately, so single player and
 * multiplayer go through exactly the same code.
 */
public class OrnitheAzureLibNetwork implements AzureLibNetwork {

    public static final String CHANNEL_PATH = "packet";

    /** Client-to-server channel (hitbox poses and melee/interact claims). Only the server ever receives on it. */
    public static final String SERVERBOUND_CHANNEL_PATH = "serverbound";

    private static final Map<ResourceLocation, Integer> SERVERBOUND_IDS = new HashMap<>();

    private static NamespacedIdentifier serverboundChannel;

    private static final List<Function<AzByteBuf, ? extends AbstractPacket>> DECODERS = new ArrayList<>();

    private static final Map<ResourceLocation, Integer> IDS = new HashMap<>();

    private static NamespacedIdentifier channel;

    private boolean registered;

    /** Registers the {@code azurelib:packet} channel with OSL. Called from the common entrypoint. */
    public static synchronized void registerChannel() {
        if (channel == null) {
            channel = ChannelRegistry.register(ChannelIdentifiers.from(AzureLib.MOD_ID, CHANNEL_PATH));
        }
        if (serverboundChannel == null) {
            serverboundChannel = ChannelRegistry.register(
                ChannelIdentifiers.from(AzureLib.MOD_ID, SERVERBOUND_CHANNEL_PATH)
            );
        }
    }

    public static NamespacedIdentifier serverboundChannel() {
        registerChannel();
        return serverboundChannel;
    }

    public static NamespacedIdentifier channel() {
        registerChannel();
        return channel;
    }

    /** Client side: decode and run AzureLib packets on the client thread. Called from the client entrypoint. */
    public static void registerClientListener() {
        ClientPlayNetworking.registerListener(channel(), RawPayload::new, (context, payload) -> {
            context.ensureOnMainThread();
            receive(payload.bytes);
        });
    }

    private static void registerPacket(ResourceLocation id, Function<AzByteBuf, ? extends AbstractPacket> decoder) {
        IDS.put(id, DECODERS.size());
        DECODERS.add(decoder);
    }

    @Override
    public void registerClientReceiverPackets() {
        if (this.registered) {
            return;
        }
        this.registered = true;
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
        // Both sides register in the same order, so the one-byte ids line up.
        AzServerboundPackets.register(this);
    }

    @Override
    public <P extends AzServerboundPacket> void registerServerbound(
        ResourceLocation id,
        Class<P> type,
        Function<AzByteBuf, P> decoder
    ) {
        if (SERVERBOUND_IDS.containsKey(id)) {
            return;
        }
        SERVERBOUND_IDS.put(id, SERVERBOUND_IDS.size());
    }

    /**
     * Sends a packet to the server. In single player there is no server to send to and the client world is the
     * authoritative one, so the packet is handled immediately with the local player as its sender.
     * <p>
     * Client only: callers are client hooks.
     */
    @Override
    public void sendToServer(AzServerboundPacket packet) {
        PlayerEntity player = mod.azure.azurelib.platform.mc.McClient.player();
        if (player == null) {
            return;
        }

        if (!Mc.isClientSide(Mc.world(player))) {
            packet.handleServer(player);
            return;
        }

        if (!ClientPlayNetworking.isPlayReady(serverboundChannel())) {
            return;
        }

        Integer id = SERVERBOUND_IDS.get(packet.id());
        if (id == null) {
            throw new IllegalStateException("Unregistered AzureLib serverbound packet " + packet.id());
        }
        ByteBuf raw = new ByteBuf();
        AzByteBuf buffer = new AzByteBuf(raw);
        buffer.writeByte(id);
        packet.write(buffer);

        ClientPlayNetworking.send(serverboundChannel(), new RawPayload(raw.toByteArray()));
    }

    @Override
    public void sendToTrackingEntityAndSelf(AbstractPacket packet, Entity entityToTrack) {
        sendAround(packet, Mc.world(entityToTrack));
    }

    @Override
    public void sendToEntitiesTrackingChunk(AbstractPacket packet, World level, BlockPos blockPos) {
        sendAround(packet, level);
    }

    private void sendAround(AbstractPacket packet, World world) {
        if (world != null && !Mc.isClientSide(world)) {
            receive(encode(packet));
        }
    }

    private static byte[] encode(AbstractPacket packet) {
        Integer id = IDS.get(packet.getPacketID());
        if (id == null) {
            throw new IllegalStateException("Unregistered AzureLib packet " + packet.getPacketID());
        }
        ByteBuf raw = new ByteBuf();
        AzByteBuf buffer = new AzByteBuf(raw);
        buffer.writeByte(id);
        packet.encode(buffer);
        return raw.toByteArray();
    }

    /** Decodes and handles a packet received from the server. Runs on the client thread. */
    public static void receive(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return;
        }
        AzByteBuf buffer = new AzByteBuf(ByteBuf.wrap(bytes));
        int id = buffer.readUnsignedByte();
        if (id >= DECODERS.size()) {
            AzureLib.LOGGER.error("Unknown AzureLib packet id {}", id);
            return;
        }
        try {
            AbstractPacket packet = DECODERS.get(id).apply(buffer);
            if (packet != null) {
                packet.handle();
            }
        } catch (RuntimeException e) {
            AzureLib.LOGGER.error("Failed to handle AzureLib packet {}", id, e);
        }
    }

    /**
     * Opaque OSL payload carrying one already-encoded AzureLib packet. Length-prefixed so it doesn't rely on knowing
     * how many bytes remain in the buffer.
     */
    public static final class RawPayload implements PacketPayload {

        private byte[] bytes;

        public RawPayload() {
            this(new byte[0]);
        }

        public RawPayload(byte[] bytes) {
            this.bytes = bytes;
        }

        @Override
        public void read(PacketBuffer buffer) throws IOException {
            int length = buffer.readInt();
            if (length < 0 || length > 1_048_576) {
                throw new IOException("Bad AzureLib payload length " + length);
            }
            this.bytes = new byte[length];
            buffer.readBytes(this.bytes);
        }

        @Override
        public void write(PacketBuffer buffer) throws IOException {
            buffer.writeInt(this.bytes.length);
            buffer.writeBytes(this.bytes);
        }
    }
}
