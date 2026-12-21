package mod.azure.azurelib.common.simple;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.dispatch.AzDispatchSide;
import mod.azure.azurelib.common.animation.impl.AzItemAnimator;
import mod.azure.azurelib.common.animation.pose.AzPoseModifierRegistry;

@SuppressWarnings("unused")
public class AzSimpleItemAnimator extends AzItemAnimator implements AzSimpleAnimatorHandle {

    private final AzSimpleConfig<ItemStack> simpleConfig;

    private final AzSimpleAnimationResolver<ItemStack> resolver;

    public AzSimpleItemAnimator(AzSimpleConfig<ItemStack> simpleConfig) {
        super(simpleConfig.animatorConfig());
        this.simpleConfig = simpleConfig;
        this.resolver = new AzSimpleAnimationResolver<>(this, simpleConfig);
    }

    @Override
    public final void registerControllers(AzAnimationControllerContainer<ItemStack> animationControllerContainer) {
        resolver.registerControllers(animationControllerContainer);
        registerAdditionalControllers(animationControllerContainer);
    }

    protected void registerAdditionalControllers(
        AzAnimationControllerContainer<ItemStack> animationControllerContainer
    ) {}

    @Override
    protected void registerPoseModifiers(AzPoseModifierRegistry<ItemStack> modifiers) {
        resolver.registerPoseModifiers(modifiers);
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(ItemStack animatable) {
        return simpleConfig.animationLocation(animatable);
    }

    @Override
    public @NotNull List<ResourceLocation> getAnimationLocations(ItemStack animatable) {
        return simpleConfig.animationLocations(getAnimationLocation(animatable));
    }

    @Override
    public void handleSimpleAction(AzDispatchSide originSide, AzSimplePlayAction action) {
        resolver.handle(originSide, action);
    }

    public AzSimpleAnimationResolver<ItemStack> simple() {
        return resolver;
    }
}
