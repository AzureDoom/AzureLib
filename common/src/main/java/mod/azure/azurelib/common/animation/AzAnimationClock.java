package mod.azure.azurelib.common.animation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

import mod.azure.azurelib.common.util.client.RenderUtils;

public final class AzAnimationClock {

    private static double animationTick = RenderUtils.getCurrentTick();

    private static double lastRenderTick = animationTick;

    private static boolean wasFrozen;

    private AzAnimationClock() {}

    public static synchronized double getCurrentTick() {
        var level = Minecraft.getInstance().level;
        update(level != null && level.tickRateManager().isFrozen());
        return animationTick;
    }

    public static synchronized void tick(ClientLevel level) {
        var tickRateManager = level.tickRateManager();
        var frozen = tickRateManager.isFrozen();
        update(frozen);

        if (frozen && tickRateManager.runsNormally()) {
            animationTick++;
        }
    }

    private static void update(boolean frozen) {
        var currentRenderTick = RenderUtils.getCurrentTick();

        if (!frozen && !wasFrozen) {
            animationTick += currentRenderTick - lastRenderTick;
        }

        lastRenderTick = currentRenderTick;
        wasFrozen = frozen;
    }
}
