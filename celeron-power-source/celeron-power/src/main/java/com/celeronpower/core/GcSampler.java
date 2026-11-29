package com.celeronpower.core;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;

/** Turns cumulative GC MXBean counters into rates, to spot GC-induced stutter. */
public final class GcSampler {
    private long lastCount, lastTimeMs, lastWallMs;
    public volatile double perMinute, timeSharePct, avgPauseMs;
    public volatile long totalCount, totalTimeMs;

    public void sample(long wallMs) {
        long c = 0, t = 0;
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) {
            long bc = b.getCollectionCount(), bt = b.getCollectionTime();
            if (bc > 0) c += bc;
            if (bt > 0) t += bt;
        }
        if (lastWallMs != 0 && wallMs > lastWallMs) {
            long dw = wallMs - lastWallMs, dc = c - lastCount, dt = t - lastTimeMs;
            perMinute = dc * 60000.0 / dw;
            timeSharePct = 100.0 * dt / dw;
            avgPauseMs = dc > 0 ? (double) dt / dc : 0;
        }
        lastCount = c; lastTimeMs = t; lastWallMs = wallMs;
        totalCount = c; totalTimeMs = t;
    }
}
