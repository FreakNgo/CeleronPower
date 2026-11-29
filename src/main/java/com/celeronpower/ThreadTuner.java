package com.celeronpower;

import com.celeronpower.core.Diag;

/**
 * Lowers (by one step) the priority of Minecraft's background worker threads and the integrated server thread
 * so the render thread wins CPU contention on dual-core machines. Java priorities are only honoured by some
 * OSes (notably Windows); on others this is a harmless no-op. Turning the option off restores NORM_PRIORITY.
 */
public final class ThreadTuner {
    private ThreadTuner() {}

    public static void tune() {
        try {
            int wanted = CeleronPower.cfg.threadPriorities && CeleronPower.cfg.enabled ? Thread.NORM_PRIORITY - 1 : Thread.NORM_PRIORITY;
            ThreadGroup g = Thread.currentThread().getThreadGroup();
            while (g.getParent() != null) g = g.getParent();
            Thread[] all = new Thread[g.activeCount() + 32];
            int n = g.enumerate(all, true);
            for (int i = 0; i < n; i++) {
                Thread t = all[i];
                if (t == null || !t.isAlive()) continue;
                if (t.getName().startsWith("Worker-Main") && t.getPriority() != wanted) {
                    t.setPriority(wanted);
                    Diag.threadsTuned++;
                }
            }
        } catch (Throwable t) {
            CeleronPower.LOG.debug("Thread tuning skipped: {}", t.toString());
        }
    }

    /** Must be called ON the integrated server thread (ServerLifecycleEvents.SERVER_STARTED runs there). */
    public static void onServerThread() {
        try {
            Thread t = Thread.currentThread();
            if (!t.getName().contains("Server")) return;
            int wanted = CeleronPower.cfg.threadPriorities && CeleronPower.cfg.enabled ? Thread.NORM_PRIORITY - 1 : Thread.NORM_PRIORITY;
            if (t.getPriority() != wanted) { t.setPriority(wanted); Diag.threadsTuned++; }
        } catch (Throwable ignored) { }
    }
}
