package com.celeronpower;

import net.minecraft.client.MinecraftClient;

/** Cheap estimate of live particles: sampled from the particle manager every 2 ticks + spawns since. */
public final class ParticleBudget {
    private ParticleBudget() {}
    private static int sampled;
    private static int spawnedSince;

    public static int estimate() { return sampled + spawnedSince; }
    public static void noteSpawn() { spawnedSince++; }

    public static void sample(MinecraftClient mc) {
        try {
            if (mc.particleManager == null) return;
            String s = mc.particleManager.getDebugString();
            sampled = Integer.parseInt(s.trim());
            spawnedSince = 0;
        } catch (Throwable ignored) {
            // keep last estimate; the counter in noteSpawn() still bounds bursts
        }
    }
}
