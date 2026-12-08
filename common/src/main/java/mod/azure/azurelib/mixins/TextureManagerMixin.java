package mod.azure.azurelib.mixins;

import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

import mod.azure.azurelib.cache.texture.AnimatableTexture;

@Mixin(value = TextureManager.class, priority = 2010)
public abstract class TextureManagerMixin {

    @Shadow
    @Final
    private ResourceManager resourceManager;

    @Shadow
    @Final
    private Map<Identifier, ?> byPath;

    @Unique
    private boolean azurelib$registering;

    @Shadow
    public abstract <R extends TextureProvider.IntermediaryResources, H extends TextureHandle> void registerProvider(
        Identifier location,
        TextureProvider<R, H> provider
    );

    @Inject(
        method = "getTexture(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/TextureHandle;",
        at = @At("HEAD"),
        require = 0
    )
    private void azurelib$registerAnimatableTexture(
        Identifier location,
        CallbackInfoReturnable<TextureHandle> cir
    ) {
        if (this.azurelib$registering || this.byPath.containsKey(location)) {
            return;
        }

        if (!AnimatableTexture.hasAnimation(this.resourceManager, location)) {
            return;
        }

        this.azurelib$registering = true;

        try {
            this.registerProvider(location, AnimatableTexture.PROVIDER);
        } finally {
            this.azurelib$registering = false;
        }
    }
}
