import com.celeronpower.core.*;

/** Dependency-free tests for all Minecraft-independent logic. Run: ./run-logic-tests.sh */
public class LogicTests {
    static int passed, failed;
    static void check(boolean ok, String name) {
        if (ok) { passed++; System.out.println("  PASS  " + name); }
        else { failed++; System.out.println("  FAIL  " + name); }
    }
    static boolean near(double a, double b, double tol) { return Math.abs(a - b) <= tol; }

    public static void main(String[] a) throws Exception {
        frameStats(); adaptive(); adaptiveSimulation(); presets(); hardware(); settings(); gc(); probe();
        System.out.println("\n" + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    static void frameStats() {
        System.out.println("FrameStats");
        FrameStats f = new FrameStats();
        long t = 1_000_000_000L;
        f.onFrame(t);
        for (int i = 0; i < 300; i++) { t += 10_000_000L; f.onFrame(t); }
        f.refresh();
        check(near(f.fps, 100, 0.5), "steady 10ms frames -> 100 fps (got " + f.fps + ")");
        check(near(f.low1Fps, 100, 0.5), "steady 1% low == avg");
        check(f.spikes == 0, "no spikes");
        t += 200_000_000L; f.onFrame(t);          // one 200 ms hitch
        for (int i = 0; i < 50; i++) { t += 10_000_000L; f.onFrame(t); }
        f.refresh();
        check(f.spikes == 1, "one 200ms hitch counted as 1 spike (got " + f.spikes + ")");
        check(near(f.maxMs, 200, 0.01), "max frame time 200ms (got " + f.maxMs + ")");
        check(f.low1Fps < 20, "1% low reflects the hitch (got " + f.low1Fps + ")");
        check(f.fps > 50 && f.fps < 100, "1s-window fps drops after hitch but not to zero (got " + f.fps + ")");
        check(near(f.graph[f.graph.length - 1], 10, 0.01), "graph newest sample is last 10ms frame");
        // ring wrap: 5000 frames must not throw or corrupt
        for (int i = 0; i < 5000; i++) { t += 16_666_667L; f.onFrame(t); }
        f.refresh();
        check(near(f.fps, 60, 0.5) && f.spikes == 0, "after ring wrap: 60 fps, no spikes (got " + f.fps + ", " + f.spikes + ")");
    }

    static void adaptive() {
        System.out.println("AdaptiveLogic");
        AdaptiveLogic l = new AdaptiveLogic();
        long now = 0;
        check(l.evaluate(40, 30, 60, 12, 6, 12, now) == AdaptiveLogic.Action.NONE, "first bad sample alone does nothing");
        now += 2000;
        check(l.evaluate(40, 30, 60, 12, 6, 12, now) == AdaptiveLogic.Action.DOWN, "second consecutive bad sample -> DOWN");
        now += 2000;
        l.evaluate(40, 30, 60, 11, 6, 12, now); now += 2000;
        check(l.evaluate(40, 30, 60, 11, 6, 12, now) == AdaptiveLogic.Action.NONE, "cooldown blocks immediate 2nd DOWN");
        now += 6000;
        check(l.evaluate(40, 30, 60, 11, 6, 12, now) == AdaptiveLogic.Action.DOWN, "DOWN again once cooldown elapsed");

        AdaptiveLogic m = new AdaptiveLogic(); now = 0;
        boolean never = true;
        for (int i = 0; i < 100; i++) { if (m.evaluate(30, 20, 60, 6, 6, 12, now) != AdaptiveLogic.Action.NONE) never = false; now += 2000; }
        check(never, "never goes below min render distance");
        AdaptiveLogic n = new AdaptiveLogic(); now = 0; never = true;
        for (int i = 0; i < 100; i++) { if (n.evaluate(200, 150, 60, 12, 6, 12, now) != AdaptiveLogic.Action.NONE) never = false; now += 2000; }
        check(never, "never goes above max render distance");

        AdaptiveLogic g = new AdaptiveLogic(); now = 0; int ups = 0;
        for (int i = 0; i < 4; i++) { if (g.evaluate(100, 90, 60, 8, 6, 12, now) == AdaptiveLogic.Action.UP) ups++; now += 2000; }
        check(ups == 0, "needs 5 good samples before UP");
        check(g.evaluate(100, 90, 60, 8, 6, 12, now) == AdaptiveLogic.Action.UP, "5th good sample -> UP");

        AdaptiveLogic s = new AdaptiveLogic(); now = 0; boolean quiet = true;
        for (int i = 0; i < 200; i++) { if (s.evaluate(61, 50, 60, 10, 6, 12, now) != AdaptiveLogic.Action.NONE) quiet = false; now += 2000; }
        check(quiet, "sitting at target (61 fps vs 60) causes no changes");

        AdaptiveLogic c = new AdaptiveLogic();
        check(c.evaluate(60, 60, 60, 20, 6, 12, 0) == AdaptiveLogic.Action.DOWN, "current above user max is pulled down immediately");
        check(c.evaluate(60, 60, 60, 2, 6, 12, 1) == AdaptiveLogic.Action.UP, "current below user min is pulled up immediately");
        AdaptiveLogic lim = new AdaptiveLogic(); now = 0; boolean noUp = true;
        for (int i = 0; i < 100; i++) { if (lim.evaluate(60, 58, 60, 8, 6, 12, now) == AdaptiveLogic.Action.UP) noUp = false; now += 2000; }
        check(noUp, "FPS pinned at the limiter (=target) never triggers UP");
    }

    /** Model: fps = K / renderDistance. Controller must converge and stop, not oscillate forever. */
    static void adaptiveSimulation() {
        System.out.println("Adaptive controller simulation");
        for (double k : new double[]{400, 720, 1500}) {
            AdaptiveLogic l = new AdaptiveLogic();
            int rd = 16, changes = 0, lastChangeAtStep = 0;
            long now = 0;
            for (int step = 0; step < 600; step++) {          // 20 minutes of 2s evaluations
                double fps = k / rd;
                AdaptiveLogic.Action act = l.evaluate(fps, fps * 0.8, 60, rd, 6, 16, now);
                if (act == AdaptiveLogic.Action.DOWN) { rd--; changes++; lastChangeAtStep = step; }
                if (act == AdaptiveLogic.Action.UP)   { rd++; changes++; lastChangeAtStep = step; }
                now += 2000;
            }
            double finalFps = k / rd;
            boolean settled = lastChangeAtStep < 400;
            boolean ok = rd >= 6 && rd <= 16 && settled && (finalFps >= 57 || rd == 6);
            check(ok, "K=" + k + ": settled at rd=" + rd + " (" + String.format("%.1f", finalFps) + " fps) after " + changes + " changes, last at step " + lastChangeAtStep);
        }
    }

    static void presets() {
        System.out.println("Presets");
        Tier[] t = Tier.values();
        boolean mono = true;
        for (int i = 1; i < t.length; i++) {
            Settings p = new Settings(), q = new Settings();
            Presets.apply(p, t[i - 1]); Presets.apply(q, t[i]);
            if (!(p.entityDistance < q.entityDistance && p.blockEntityDistance < q.blockEntityDistance
                    && p.particleMax < q.particleMax && p.maxRenderDistance < q.maxRenderDistance
                    && Presets.vanilla(t[i - 1]).viewDistance < Presets.vanilla(t[i]).viewDistance)) mono = false;
        }
        check(mono, "every limit grows monotonically Potato -> Extreme");
        boolean consistent = true;
        for (Tier x : t) {
            Settings s = new Settings(); Presets.apply(s, x);
            consistent &= s.minRenderDistance <= s.maxRenderDistance && s.smallEntityDistance <= s.entityDistance
                    && Presets.vanilla(x).viewDistance == s.maxRenderDistance;
        }
        check(consistent, "min<=max RD, small<=entity dist, vanilla view distance == preset max RD");
        Settings d = Presets.defaults();
        check(d.preset == Tier.BALANCED && d.enabled && d.fpsLimit == 0, "defaults = Balanced, enabled, no FPS limit");
    }

    static void hardware() {
        System.out.println("HardwareProfile");
        long GB = 1L << 30;
        check(HardwareProfile.recommend(2, 2 * GB, 4 * GB, "Intel(R) HD Graphics 4000") == Tier.POTATO, "2 cores / 4 GB / Intel iGPU -> POTATO");
        check(HardwareProfile.recommend(4, 2 * GB, 8 * GB, "Intel(R) UHD Graphics 620") == Tier.LOW, "4 cores / 8 GB / Intel iGPU -> LOW");
        check(HardwareProfile.recommend(8, 4 * GB, 16 * GB, "NVIDIA GeForce RTX 3060") == Tier.EXTREME, "8 cores / 16 GB / RTX -> EXTREME");
        check(HardwareProfile.recommend(2, 2 * GB, -1, null) != null, "unknown RAM/GPU doesn't crash");
        String args = HardwareProfile.recommendedJvmArgs(4 * GB, 2);
        check(args.contains("-Xmx2G") && args.contains("ConcGCThreads=1"), "4 GB dual-core args: " + args);
        check(HardwareProfile.recommendedJvmArgs(16 * GB, 8).contains("-Xmx4G"), "16 GB machine capped at -Xmx4G");
    }

    static void settings() {
        System.out.println("Settings.validate");
        Settings s = new Settings();
        s.entityDistance = 9999; s.smallEntityDistance = 500; s.minRenderDistance = 20; s.maxRenderDistance = 4;
        s.particleMax = -5; s.fpsLimit = 3; s.targetFps = 1; s.preset = null;
        s.validate();
        check(s.entityDistance == 256 && s.smallEntityDistance == 256, "distances clamped (and small <= entity)");
        check(s.maxRenderDistance >= s.minRenderDistance, "max RD never below min RD");
        check(s.particleMax == 100 && s.fpsLimit == 20 && s.targetFps == 20 && s.preset == Tier.BALANCED, "particleMax/fpsLimit/target/preset sanitised");
        check(s.entityDistSq == 256.0 * 256.0, "derived squared distance recomputed");
        s.fpsLimit = 0; s.validate();
        check(s.fpsLimit == 0, "fpsLimit 0 (off) preserved");
    }

    static void gc() {
        System.out.println("GcSampler");
        GcSampler g = new GcSampler();
        g.sample(1000);
        for (int i = 0; i < 3; i++) { byte[][] junk = new byte[64][]; for (int j = 0; j < 64; j++) junk[j] = new byte[1 << 20]; System.gc(); }
        g.sample(6000);
        check(g.totalCount > 0 && g.perMinute > 0, "counts collections (total=" + g.totalCount + ", per min=" + String.format("%.1f", g.perMinute) + ")");
        check(g.timeSharePct >= 0 && g.timeSharePct <= 100, "time share within 0..100%");
    }

    static void probe() {
        System.out.println("SystemProbe");
        check(SystemProbe.physicalRamBytes() > 0, "physical RAM readable (" + SystemProbe.physicalRamBytes() / (1 << 20) + " MB)");
        double l = SystemProbe.systemCpuLoad();
        check(l == -1 || (l >= 0 && l <= 1), "system CPU load in range or unavailable (" + l + ")");
    }
}
