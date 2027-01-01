package mod.azure.azurelib.mixins.client;

import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mod.azure.azurelib.render.registry.AzEntityRendererRegistry;
import mod.azure.azurelib.util.client.AzRenderTick;
import mod.azure.azurelib.util.client.AzRenderedEntity;

/**
 * Installs renderers registered through {@link AzEntityRendererRegistry} once vanilla has filled the dispatcher's map
 * and wired its own renderers, so mod renderers can also replace vanilla ones.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin_AzRenderers {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void azurelib$installRenderers(CallbackInfo ci) {
        AzEntityRendererRegistry.onDispatcherCreated((EntityRenderDispatcher) (Object) this);
    }

    @Inject(method = "render(Lnet/minecraft/entity/Entity;DDDFF)V", at = @At("HEAD"))
    private void azurelib$beginEntity(
        Entity entity,
        double x,
        double y,
        double z,
        float yaw,
        float tickDelta,
        CallbackInfo ci
    ) {
        AzRenderTick.set(tickDelta);
        AzRenderedEntity.set(entity);
    }

    @Inject(method = "render(Lnet/minecraft/entity/Entity;DDDFF)V", at = @At("RETURN"))
    private void azurelib$endEntity(
        Entity entity,
        double x,
        double y,
        double z,
        float yaw,
        float tickDelta,
        CallbackInfo ci
    ) {
        AzRenderedEntity.set(null);
    }
}
