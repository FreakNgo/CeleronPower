package com.celeronpower.core;

/** All user-tunable options. Plain data so it can be (de)serialised with Gson and unit-tested. */
public final class Settings {
    public int version = 1;
    public boolean enabled = true;
    public Tier preset = Tier.BALANCED;
    public boolean overlay = false;

    public boolean entityCulling = true;
    public int entityDistance = 64;
    public int smallEntityDistance = 32;

    public boolean blockEntityCulling = true;
    public int blockEntityDistance = 48;

    public boolean particleOptimizer = true;
    public int particleMax = 2500;
    public int particleDistance = 24;

    public boolean adaptiveRenderDistance = true;
    public int targetFps = 60;
    public int minRenderDistance = 6;
    public int maxRenderDistance = 12;

    /** 0 = no limit from this mod. */
    public int fpsLimit = 0;
    public boolean backgroundFpsCap = true;
    public int backgroundFps = 15;

    public boolean threadPriorities = false;

    // Derived, not serialised.
    public transient double entityDistSq, smallEntityDistSq, blockEntityDistSq, particleDistSq;

    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    /** Clamp every value into a sane range and recompute derived fields. Cheap; call after any edit. */
    public void validate() {
        if (preset == null) preset = Tier.BALANCED;
        entityDistance = clamp(entityDistance, 16, 256);
        smallEntityDistance = clamp(smallEntityDistance, 8, entityDistance);
        blockEntityDistance = clamp(blockEntityDistance, 16, 128);
        particleMax = clamp(particleMax, 100, 20000);
        particleDistance = clamp(particleDistance, 4, 64);
        targetFps = clamp(targetFps, 20, 240);
        minRenderDistance = clamp(minRenderDistance, 2, 32);
        maxRenderDistance = clamp(maxRenderDistance, 2, 32);
        if (maxRenderDistance < minRenderDistance) maxRenderDistance = minRenderDistance;
        if (fpsLimit != 0) fpsLimit = clamp(fpsLimit, 20, 260);
        backgroundFps = clamp(backgroundFps, 5, 60);
        entityDistSq = (double) entityDistance * entityDistance;
        smallEntityDistSq = (double) smallEntityDistance * smallEntityDistance;
        blockEntityDistSq = (double) blockEntityDistance * blockEntityDistance;
        particleDistSq = (double) particleDistance * particleDistance;
    }
}
