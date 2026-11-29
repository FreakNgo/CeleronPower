package com.celeronpower.core;

/**
 * Preset definitions. Interpretation: POTATO = most aggressive savings, EXTREME = most headroom
 * (lightest intervention, for strong hardware). Edit the tables below to change that.
 */
public final class Presets {
    private Presets() {}

    public static void apply(Settings s, Tier t) {
        s.preset = t;
        switch (t) {
            case POTATO   -> set(s, 32, 16, 24,  600, 12, true,  4,  6, true);
            case LOW      -> set(s, 48, 24, 32, 1200, 16, true,  5,  8, true);
            case BALANCED -> set(s, 64, 32, 48, 2500, 24, true,  6, 12, false);
            case EXTREME  -> set(s, 96, 48, 64, 5000, 32, false, 8, 16, false);
        }
        s.entityCulling = true;
        s.blockEntityCulling = true;
        s.particleOptimizer = true;
        s.backgroundFpsCap = true;
        s.validate();
    }

    private static void set(Settings s, int ent, int small, int be, int pMax, int pDist,
                            boolean adaptive, int minRd, int maxRd, boolean threads) {
        s.entityDistance = ent; s.smallEntityDistance = small; s.blockEntityDistance = be;
        s.particleMax = pMax; s.particleDistance = pDist;
        s.adaptiveRenderDistance = adaptive; s.minRenderDistance = minRd; s.maxRenderDistance = maxRd;
        s.threadPriorities = threads;
    }

    public static VanillaTargets vanilla(Tier t) {
        return switch (t) {
            //                            view sim  fast  cloud part  ao     blend mip scale shadows
            case POTATO   -> new VanillaTargets( 6,  5, true,  0, 0, false, 0, 0, 0.5,  false);
            case LOW      -> new VanillaTargets( 8,  6, true,  0, 1, false, 1, 1, 0.75, false);
            case BALANCED -> new VanillaTargets(12,  8, false, 1, 1, true,  3, 2, 1.0,  true);
            case EXTREME  -> new VanillaTargets(16, 12, false, 2, 2, true,  5, 4, 1.5,  true);
        };
    }

    /** Fresh defaults = BALANCED preset with all non-preset options reset. */
    public static Settings defaults() {
        Settings s = new Settings();
        apply(s, Tier.BALANCED);
        return s;
    }
}
