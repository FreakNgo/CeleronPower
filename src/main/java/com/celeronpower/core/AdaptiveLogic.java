package com.celeronpower.core;

/**
 * Decision logic for the adaptive render distance. Pure and deterministic so it can be tested.
 * Hysteresis: needs repeated evidence plus a cooldown, so it can't flap (each change forces a terrain reschedule).
 */
public final class AdaptiveLogic {
    public enum Action { NONE, DOWN, UP }

    public static final long DOWN_COOLDOWN_MS = 8_000;
    public static final long UP_COOLDOWN_MS = 25_000;
    public static final int DOWN_STREAK = 2;
    public static final int UP_STREAK = 5;

    private int bad, good;
    private long lastChangeMs = Long.MIN_VALUE / 4;

    public void reset() { bad = 0; good = 0; }

    public Action evaluate(double fps, double low1Fps, int target, int cur, int min, int max, long nowMs) {
        if (max < min) max = min;
        if (cur > max) return commit(Action.DOWN, nowMs);
        if (cur < min) return commit(Action.UP, nowMs);

        boolean isBad = fps < target * 0.95;
        boolean isGood = fps > target * 1.15 && low1Fps > target * 0.70;

        if (isBad) {
            bad++; good = 0;
            if (bad >= DOWN_STREAK && cur > min && nowMs - lastChangeMs >= DOWN_COOLDOWN_MS)
                return commit(Action.DOWN, nowMs);
        } else if (isGood) {
            good++; bad = 0;
            if (good >= UP_STREAK && cur < max && nowMs - lastChangeMs >= UP_COOLDOWN_MS)
                return commit(Action.UP, nowMs);
        } else {
            bad = 0; good = 0;
        }
        return Action.NONE;
    }

    private Action commit(Action a, long nowMs) {
        lastChangeMs = nowMs; bad = 0; good = 0;
        return a;
    }
}
