package mod.azure.azurelib.util.client;

import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.common.TickType;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

import java.util.EnumSet;

@SideOnly(Side.CLIENT)
public final class AzRenderTick implements ITickHandler {

    private static float partialTicks;

    public static float partialTicks() {
        return partialTicks;
    }

    @Override
    public void tickStart(EnumSet<TickType> type, Object... tickData) {
        partialTicks = (Float) tickData[0];
    }

    @Override
    public void tickEnd(EnumSet<TickType> type, Object... tickData) {}

    @Override
    public EnumSet<TickType> ticks() {
        return EnumSet.of(TickType.RENDER);
    }

    @Override
    public String getLabel() {
        return "AzureLib partial ticks";
    }
}
