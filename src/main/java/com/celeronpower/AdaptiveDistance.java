package com.celeronpower;

import com.celeronpower.core.AdaptiveLogic;
import com.celeronpower.core.Diag;
import com.celeronpower.core.FrameStats;
import com.celeronpower.core.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

/** Applies AdaptiveLogic decisions to the vanilla render-distance option (1 chunk at a time, with hysteresis). */
public final class AdaptiveDistance {
    private AdaptiveDistance() {}
    private static ClientWorld lastWorld;
    private static int warmup, timer;

    public static void tick(MinecraftClient mc) {
        Settings s = CeleronPower.cfg;
        ClientWorld w = mc.world;
        if (w != lastWorld) { lastWorld = w; warmup = 400; timer = 0; CeleronPower.ADAPTIVE.reset(); } // let chunks load first
        if (!s.adaptiveRenderDistance || w == null) return;
        if (warmup > 0) { warmup--; return; }
        if (mc.currentScreen != null || !CeleronPower.isFocused(mc)) return; // menus/background FPS are not representative
        if (++timer < 40) return;
        timer = 0;

        FrameStats f = CeleronPower.FRAMES;
        int cur = mc.options.getViewDistance().getValue();
        AdaptiveLogic.Action a = CeleronPower.ADAPTIVE.evaluate(f.fps, f.low1Fps, s.targetFps, cur,
                s.minRenderDistance, s.maxRenderDistance, System.currentTimeMillis());
        if (a == AdaptiveLogic.Action.NONE) return;
        int next = a == AdaptiveLogic.Action.DOWN ? cur - 1 : cur + 1;
        try {
            mc.options.getViewDistance().setValue(next);
            Diag.adaptiveChanges++;
            CeleronPower.LOG.info("Adaptive render distance {} -> {} (fps {}, 1% low {})", cur, next, Math.round(f.fps), Math.round(f.low1Fps));
        } catch (Throwable t) {
            CeleronPower.LOG.warn("Adaptive render distance failed: {}", t.toString());
        }
    }
}
