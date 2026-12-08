package mod.azure.azurelib.mixins;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.azurelib.AzureLib;
import mod.azure.azurelib.render.item.AzItemSpecialRenderer;

@Mixin(SpecialModelRenderers.class)
public abstract class SpecialModelRenderersMixin {

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void azurelib$registerSpecialRenderer(
        WritableRegistry<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registry,
        CallbackInfo ci
    ) {
        Registry.register(registry, AzureLib.modResource("azurelib"), AzItemSpecialRenderer.Unbaked.MAP_CODEC);
    }
}
