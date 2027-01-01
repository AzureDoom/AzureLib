package mod.azure.azurelib.render.layer;

import net.minecraft.client.renderer.tileentity.TileEntitySkullRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

final class AzSkullRenderHelper {

    private AzSkullRenderHelper() {}

    static void renderSkull(ItemStack stack) {
        if (TileEntitySkullRenderer.skullRenderer == null) {
            return;
        }

        String owner = "";
        NBTTagCompound tag = stack.getTagCompound();

        if (tag != null && tag.hasKey("SkullOwner")) {
            owner = tag.getString("SkullOwner");
        }

        TileEntitySkullRenderer.skullRenderer.func_82393_a(0.0F, 0.0F, 0.0F, 1, 0.0F, stack.getItemDamage(), owner);
    }
}
