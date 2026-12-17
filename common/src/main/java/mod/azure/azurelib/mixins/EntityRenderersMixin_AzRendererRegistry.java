package mod.azure.azurelib.mixins;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

import mod.azure.azurelib.render.entity.AzEntityRendererRegistry;

@Mixin(EntityRenderers.class)
public abstract class EntityRenderersMixin_AzRendererRegistry {

    @Inject(
        method = "createEntityRenderers",
        at = @At("RETURN"),
        cancellable = true
    )
    private static void azurelib$replaceEntityRenderers(
        EntityRendererProvider.Context context,
        CallbackInfoReturnable<Map<EntityType<?>, EntityRenderer<?, ?>>> cir
    ) {
        var renderers = cir.getReturnValue();
        var replacements = AzEntityRendererRegistry.applyReplacements(
            renderers,
            context
        );

        if (replacements != renderers) {
            cir.setReturnValue(replacements);
        }
    }
}
