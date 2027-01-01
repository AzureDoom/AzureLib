package mod.azure.azurelib.network.packet;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import mod.azure.azurelib.animation.AzAnimator;
import mod.azure.azurelib.animation.AzAnimatorAccessor;
import mod.azure.azurelib.animation.dispatch.AzDispatchSide;
import mod.azure.azurelib.animation.dispatch.AzPendingDispatches;
import mod.azure.azurelib.animation.dispatch.command.AzCommand;
import mod.azure.azurelib.network.AbstractPacket;
import mod.azure.azurelib.network.AzByteBuf;
import mod.azure.azurelib.platform.services.AzureLibNetwork;
import mod.azure.azurelib.util.client.ClientUtils;
import mod.azure.azurelib.util.math.BlockPos;
import mod.azure.azurelib.util.AzIdentifier;

public class AzBlockEntityDispatchCommandPacket extends AbstractPacket {

    private final BlockPos blockPos;

    private final AzCommand dispatchCommand;

    public AzBlockEntityDispatchCommandPacket(
        BlockPos blockPos,
        AzCommand dispatchCommand
    ) {
        this.blockPos = blockPos;
        this.dispatchCommand = dispatchCommand;
    }

    @Override
    public void encode(AzByteBuf buf) {
        buf.writeBlockPos(this.blockPos);
        AzCommand.ENCODER.accept(buf, this.dispatchCommand);
    }

    @Override
    public AzIdentifier getPacketID() {
        return AzureLibNetwork.AZ_BLOCKENTITY_DISPATCH_COMMAND_SYNC_PACKET_ID;
    }

    public static AzBlockEntityDispatchCommandPacket receive(AzByteBuf buf) {
        BlockPos blockPos = buf.readBlockPos(); // Decode block position
        AzCommand dispatchCommand = AzCommand.DECODER.apply(buf); // Decode AzCommand
        return new AzBlockEntityDispatchCommandPacket(blockPos, dispatchCommand); // Create a new packet instance
    }

    @Override
    public void handle() {
        World level = ClientUtils.getLevel();
        TileEntity blockEntity = level == null
            ? null
            : level.getBlockTileEntity(blockPos.getX(), blockPos.getY(), blockPos.getZ());

        if (blockEntity == null) {
            return;
        }

        AzAnimator<Object, TileEntity> animator = AzAnimatorAccessor.getOrNull(blockEntity);

        if (animator != null && BlockPos.of(animator.context().animatable()).equals(blockPos)) {
            dispatchCommand.actions().forEach(action -> action.handle(AzDispatchSide.SERVER, animator));
            animator.forEachLinkedAnimator(
                linked -> dispatchCommand.actions().forEach(action -> action.handle(AzDispatchSide.SERVER, linked))
            );
        } else {
            AzPendingDispatches.enqueue(
                blockEntity,
                an -> dispatchCommand.actions().forEach(a -> a.handle(AzDispatchSide.SERVER, an))
            );
        }
    }
}
