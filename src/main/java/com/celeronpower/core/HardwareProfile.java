package com.celeronpower.core;

import java.util.Locale;

/** Heuristics that turn hardware facts into a suggested preset and JVM arguments. */
public final class HardwareProfile {
    private HardwareProfile() {}
    private static final long GB = 1L << 30;

    public static Tier recommend(int cores, long maxHeapBytes, long physRamBytes, String gpu) {
        String g = gpu == null ? "" : gpu.toLowerCase(Locale.ROOT);
        int score = 0;
        if (cores <= 2) score += 2; else if (cores <= 4) score += 1;
        if (physRamBytes > 0) {
            if (physRamBytes <= 4 * GB + GB / 2) score += 2; else if (physRamBytes <= 8 * GB + GB / 2) score += 1;
        }
        // A 2 GB heap is the stock launcher default, so only a clearly starved heap counts.
        if (maxHeapBytes > 0 && maxHeapBytes <= GB + GB / 5) score += 1;
        boolean intel = g.contains("intel");
        boolean discrete = g.contains("nvidia") || g.contains("geforce") || g.contains("radeon rx") || g.contains("quadro");
        if (intel) score += 2;
        if (discrete) score -= 1;
        if (score >= 5) return Tier.POTATO;
        if (score >= 3) return Tier.LOW;
        if (score >= 1) return Tier.BALANCED;
        return Tier.EXTREME;
    }

    /** Conservative, widely used client flags. Gains depend on the machine; measure before keeping them. */
    public static String recommendedJvmArgs(long physRamBytes, int cores) {
        int xmx; int xms;
        if (physRamBytes <= 0 || physRamBytes <= 4 * GB + GB / 2) { xmx = 2; xms = 1; }
        else if (physRamBytes <= 6 * GB + GB / 2) { xmx = 3; xms = 1; }
        else { xmx = 4; xms = 2; }
        StringBuilder sb = new StringBuilder();
        sb.append("-Xmx").append(xmx).append("G -Xms").append(xms).append("G ");
        sb.append("-XX:+UseG1GC -XX:MaxGCPauseMillis=50 -XX:+ParallelRefProcEnabled -XX:+DisableExplicitGC");
        if (cores <= 2) sb.append(" -XX:ParallelGCThreads=2 -XX:ConcGCThreads=1");
        return sb.toString();
    }
}
