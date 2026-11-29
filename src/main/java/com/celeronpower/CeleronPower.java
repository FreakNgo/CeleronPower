package com.celeronpower;

import com.celeronpower.core.*;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/** Central state hub. Everything here is touched from the main/render thread only (except volatile snapshots). */
public final class CeleronPower {
    private CeleronPower() {}

    public static final Logger LOG = LoggerFactory.getLogger("CeleronPower");
    public static volatile Settings cfg = Presets.defaults();
    public static final FrameStats FRAMES = new FrameStats();
    public static final GcSampler GC = new GcSampler();
    public static final AdaptiveLogic ADAPTIVE = new AdaptiveLogic();

    public static volatile String gpuRenderer = "Detecting...", gpuVendor = "", glVersion = "";
    public static volatile Tier recommended = null;
    public static volatile double cpuProcess = -1, cpuSystem = -1;
    public static volatile String[] overlayLines = {"Celeron Power"};

    private static boolean gpuProbed;
    private static long tick;

    /** Called at the start of every rendered frame (MinecraftClient#render). */
    public static void onFrame() {
        FRAMES.onFrame(System.nanoTime());
        Diag.frames++;
        if (!gpuProbed) { gpuProbed = true; probeGpu(); }
    }

    private static void probeGpu() {
        try {
            String r = GL11.glGetString(GL11.GL_RENDERER);
            String v = GL11.glGetString(GL11.GL_VENDOR);
            String ver = GL11.glGetString(GL11.GL_VERSION);
            gpuRenderer = r == null ? "Unknown" : r;
            gpuVendor = v == null ? "" : v;
            glVersion = ver == null ? "" : ver;
        } catch (Throwable t) {
            gpuRenderer = "Unavailable";
        }
        recommended = HardwareProfile.recommend(Runtime.getRuntime().availableProcessors(),
                Runtime.getRuntime().maxMemory(), SystemProbe.physicalRamBytes(), gpuRenderer + " " + gpuVendor);
        LOG.info("GPU: {} | CPU cores: {} | suggested preset: {}", gpuRenderer, Runtime.getRuntime().availableProcessors(), recommended);
    }

    /** Hook for MinecraftClient#getFramerateLimit: returns the effective limit. */
    public static int adjustFramerateLimit(int vanilla, MinecraftClient mc) {
        Diag.fpsLimitCalls++;
        Settings s = cfg;
        if (!s.enabled) return vanilla;
        int out = vanilla;
        if (s.fpsLimit > 0) out = Math.min(out, s.fpsLimit);
        if (s.backgroundFpsCap && !isFocused(mc)) out = Math.min(out, s.backgroundFps);
        return out;
    }

    public static boolean isFocused(MinecraftClient mc) {
        try {
            return GLFW.glfwGetWindowAttrib(mc.getWindow().getHandle(), GLFW.GLFW_FOCUSED) != 0;
        } catch (Throwable t) {
            return true;
        }
    }

    public static void onClientTick(MinecraftClient mc) {
        tick++;
        if (tick % 10 == 0) FRAMES.refresh();
        if (tick % 2 == 0) ParticleBudget.sample(mc);
        if (tick % 20 == 0) {
            cpuProcess = SystemProbe.processCpuLoad();
            cpuSystem = SystemProbe.systemCpuLoad();
            updateOverlay();
        }
        if (tick % 100 == 0) GC.sample(System.currentTimeMillis());
        if (tick % 1200 == 0) ThreadTuner.tune();
        if (cfg.enabled) AdaptiveDistance.tick(mc);
    }

    private static void updateOverlay() {
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
        FrameStats f = FRAMES;
        String cpu = cpuProcess < 0 ? "n/a" : String.format(Locale.ROOT, "%.0f%%", cpuProcess * 100);
        overlayLines = new String[]{
                String.format(Locale.ROOT, "FPS %.0f  (%.1f ms)  1%% low %.0f", f.fps, f.avgMs, f.low1Fps),
                String.format(Locale.ROOT, "RAM %d/%d MB  CPU %s  GC %.0f/min", used, max, cpu, GC.perMinute)
        };
    }
}
