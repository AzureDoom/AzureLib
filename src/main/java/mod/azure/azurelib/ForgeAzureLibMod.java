package mod.azure.azurelib;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkMod;

import mod.azure.azurelib.client.AzureLibClientInit;

/**
 * Forge entry point for AzureLib on Minecraft 1.6.4.
 */
@NetworkMod(clientSideRequired = true)
@Mod(modid = AzureLib.MOD_ID, name = AzureLib.MOD_NAME, useMetadata = true, acceptedMinecraftVersions = "[1.6.4]")
public final class ForgeAzureLibMod {

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        AzureLib.initialize();
        if (event.getSide().isClient()) {
            // Kept in a separate class so that no client-only class is touched on a dedicated server.
            AzureLibClientInit.init();
        }
    }
}
