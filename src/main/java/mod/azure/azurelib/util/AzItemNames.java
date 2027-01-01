package mod.azure.azurelib.util;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;

import java.util.Locale;
import javax.annotation.Nullable;

public final class AzItemNames {

    private AzItemNames() {
        throw new UnsupportedOperationException();
    }

    @Nullable
    public static String nameOf(@Nullable Item item) {
        if (item == null) {
            return null;
        }

        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(item);

        if (id != null) {
            return (id.modId + ":" + id.name).toLowerCase(Locale.ROOT);
        }

        String name = item.getUnlocalizedName();

        if (name == null) {
            return null;
        }

        if (name.startsWith("item.") || name.startsWith("tile.")) {
            name = name.substring("item.".length());
        }

        if (name.isEmpty() || name.equals("null")) {
            return null;
        }

        return (name.indexOf(':') < 0 ? "minecraft:" + name : name).toLowerCase(Locale.ROOT);
    }
}
