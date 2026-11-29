package com.celeronpower.core;

import java.io.BufferedReader;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** CPU/RAM facts via JDK APIs only. GPU name is read from OpenGL on the Minecraft side. */
public final class SystemProbe {
    private SystemProbe() {}
    private static volatile String cpuName = "Detecting...";

    public static String cpuName() { return cpuName; }

    public static void startAsyncCpuDetect() {
        Thread t = new Thread(() -> cpuName = detectCpuName(), "CeleronPower-CPUProbe");
        t.setDaemon(true);
        t.start();
    }

    static String detectCpuName() {
        String os = System.getProperty("os.name", "").toLowerCase();
        try {
            if (os.contains("win")) {
                String out = run("reg", "query", "HKLM\\HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0", "/v", "ProcessorNameString");
                if (out != null) for (String line : out.split("\\R")) {
                    int i = line.indexOf("REG_SZ");
                    if (i >= 0) return line.substring(i + 6).trim();
                }
                String env = System.getenv("PROCESSOR_IDENTIFIER");
                if (env != null && !env.isBlank()) return env.trim();
            } else if (os.contains("mac")) {
                String out = run("sysctl", "-n", "machdep.cpu.brand_string");
                if (out != null && !out.isBlank()) return out.trim();
            } else {
                try (BufferedReader r = Files.newBufferedReader(Path.of("/proc/cpuinfo"))) {
                    String l;
                    while ((l = r.readLine()) != null) {
                        if (l.startsWith("model name")) {
                            int i = l.indexOf(':');
                            if (i > 0) return l.substring(i + 1).trim();
                        }
                    }
                }
            }
        } catch (Exception ignored) { }
        return System.getProperty("os.arch", "unknown");
    }

    private static String run(String... cmd) throws Exception {
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        if (!p.waitFor(3, TimeUnit.SECONDS)) { p.destroyForcibly(); return null; }
        return new String(p.getInputStream().readAllBytes());
    }

    public static long physicalRamBytes() {
        try {
            OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
            if (os instanceof com.sun.management.OperatingSystemMXBean x) return x.getTotalMemorySize();
        } catch (Throwable ignored) { }
        return -1;
    }

    /** Fraction 0..1 of this process' CPU use across all cores, or -1 if unavailable. */
    public static double processCpuLoad() {
        try {
            OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
            if (os instanceof com.sun.management.OperatingSystemMXBean x) {
                double v = x.getProcessCpuLoad();
                return v < 0 || Double.isNaN(v) ? -1 : v;
            }
        } catch (Throwable ignored) { }
        return -1;
    }

    /** Fraction 0..1 of whole-system CPU use, or -1 if unavailable. */
    public static double systemCpuLoad() {
        try {
            OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
            if (os instanceof com.sun.management.OperatingSystemMXBean x) {
                double v = x.getCpuLoad();
                return v < 0 || Double.isNaN(v) ? -1 : v;
            }
        } catch (Throwable ignored) { }
        return -1;
    }
}
