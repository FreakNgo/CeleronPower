package com.celeronpower.core;

/** Vanilla video options a preset wants. Converted to GameOptions on the Minecraft side. */
public final class VanillaTargets {
    public final int viewDistance, simulationDistance;
    public final boolean fastGraphics;
    /** 0 = off, 1 = fast, 2 = fancy */
    public final int clouds;
    /** 0 = minimal, 1 = decreased, 2 = all */
    public final int particles;
    public final boolean ambientOcclusion;
    public final int biomeBlend, mipmap;
    public final double entityScaling;
    public final boolean entityShadows;

    public VanillaTargets(int view, int sim, boolean fast, int clouds, int particles, boolean ao,
                          int blend, int mip, double entityScaling, boolean shadows) {
        this.viewDistance = view; this.simulationDistance = sim; this.fastGraphics = fast;
        this.clouds = clouds; this.particles = particles; this.ambientOcclusion = ao;
        this.biomeBlend = blend; this.mipmap = mip; this.entityScaling = entityScaling;
        this.entityShadows = shadows;
    }
}
