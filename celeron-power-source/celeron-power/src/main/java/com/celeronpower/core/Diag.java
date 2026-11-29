package com.celeronpower.core;

/** Plain counters proving which hooks are live in a running game. Render/main thread only. */
public final class Diag {
    private Diag() {}
    public static long frames;
    public static long fpsLimitCalls;
    public static long entityChecks, entityCulled;
    public static long blockEntityChecks, blockEntityCulled;
    public static long particleChecks, particleDropped;
    public static long adaptiveChanges;
    public static long threadsTuned;
}
