package com.celeronpower.core;

import java.util.Arrays;

/** Allocation-free frame-time recorder. onFrame() per frame; refresh() a few times per second. */
public final class FrameStats {
    private static final int CAP = 1024; // power of two
    private final long[] ring = new long[CAP];
    private final long[] scratch = new long[CAP];
    private long count;
    private long lastNs;

    public volatile double fps, avgMs, low1Fps, maxMs;
    public volatile int spikes; // frames > 50 ms within the last (up to) 600 frames
    /** Last 120 frame times in ms, oldest first, right-aligned. */
    public final float[] graph = new float[120];

    public void onFrame(long nowNs) {
        if (lastNs != 0) {
            ring[(int) (count & (CAP - 1))] = nowNs - lastNs;
            count++;
        }
        lastNs = nowNs;
    }

    public void refresh() {
        int avail = (int) Math.min(count, CAP);
        if (avail == 0) return;
        long sum = 0; int n = 0;
        for (int i = 0; i < avail && sum < 1_000_000_000L; i++) {
            sum += ring[(int) ((count - 1 - i) & (CAP - 1))];
            n++;
        }
        double avgNs = (double) sum / n;
        fps = 1e9 / avgNs;
        avgMs = avgNs / 1e6;

        int w = Math.min(avail, 600);
        long mx = 0; int spk = 0;
        for (int i = 0; i < w; i++) {
            long v = ring[(int) ((count - 1 - i) & (CAP - 1))];
            scratch[i] = v;
            if (v > mx) mx = v;
            if (v > 50_000_000L) spk++;
        }
        Arrays.sort(scratch, 0, w);
        int k = Math.max(1, w / 100);
        long worst = 0;
        for (int i = 0; i < k; i++) worst += scratch[w - 1 - i];
        low1Fps = 1e9 / ((double) worst / k);
        maxMs = mx / 1e6;
        spikes = spk;

        int g = Math.min(graph.length, avail);
        Arrays.fill(graph, 0f);
        for (int i = 0; i < g; i++) graph[graph.length - 1 - i] = ring[(int) ((count - 1 - i) & (CAP - 1))] / 1e6f;
    }
}
