package mod.azure.azurelib.common.simple;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.dispatch.AzDispatchSide;
import mod.azure.azurelib.common.animation.impl.AzEntityAnimator;
import mod.azure.azurelib.common.animation.pose.AzPoseModifierRegistry;

@SuppressWarnings("unused")
public class AzSimpleEntityAnimator<T extends Entity> extends AzEntityAnimator<T> implements AzSimpleAnimatorHandle {

    private final AzSimpleConfig<T> simpleConfig;

    private final AzSimpleAnimationResolver<T> resolver;

    public AzSimpleEntityAnimator(AzSimpleConfig<T> simpleConfig) {
        super(simpleConfig.animatorConfig());
        this.simpleConfig = simpleConfig;
        this.resolver = new AzSimpleAnimationResolver<>(this, simpleConfig);
    }

    @Override
    public final void registerControllers(AzAnimationControllerContainer<T> animationControllerContainer) {
        resolver.registerControllers(animationControllerContainer);
        registerAdditionalControllers(animationControllerContainer);
    }

    protected void registerAdditionalControllers(AzAnimationControllerContainer<T> animationControllerContainer) {}

    @Override
    protected void registerPoseModifiers(AzPoseModifierRegistry<T> modifiers) {
        resolver.registerPoseModifiers(modifiers);
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(T animatable) {
        return simpleConfig.animationLocation(animatable);
    }

    @Override
    public @NotNull List<ResourceLocation> getAnimationLocations(T animatable) {
        return simpleConfig.animationLocations(getAnimationLocation(animatable));
    }

    @Override
    public void handleSimpleAction(AzDispatchSide originSide, AzSimplePlayAction action) {
        resolver.handle(originSide, action);
    }

    public AzSimpleAnimationResolver<T> simple() {
        return resolver;
    }
}
