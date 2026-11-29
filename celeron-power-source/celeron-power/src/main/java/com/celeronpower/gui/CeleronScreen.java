package com.celeronpower.gui;

import com.celeronpower.CeleronPower;
import com.celeronpower.ConfigIO;
import com.celeronpower.VanillaOptions;
import com.celeronpower.core.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

public final class CeleronScreen extends Screen {
    private static final int ROW_H = 24;
    private static final String VERSION = "v1.0.0";

    private final Screen parent;
    private int tab, scroll;
    private int px, py, pw, ph, cx0, cy0, cx1, cy1;
    private final List<ClickableWidget[]> rows = new ArrayList<>();
    private String status = "";
    private long statusUntil;
    private String jvmFlags = "";

    public CeleronScreen(Screen parent) {
        super(Text.literal("Celeron Power"));
        this.parent = parent;
        try {
            jvmFlags = String.join(" ", ManagementFactory.getRuntimeMXBean().getInputArguments());
        } catch (Throwable ignored) { }
    }

    private static Settings c() { return CeleronPower.cfg; }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        rows.clear();
        pw = Math.min(width - 12, 440);
        ph = Math.min(height - 12, 270);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cx0 = px + 8; cx1 = px + pw - 8; cy0 = py + 50; cy1 = py + ph - 30;

        String[] names = {"Dashboard", "Optimizations", "System"};
        int tw = (cx1 - cx0 - 8) / 3;
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            addDrawableChild(new FlatButton(cx0 + i * (tw + 4), py + 26, tw, 18, names[i],
                    () -> { tab = idx; scroll = 0; reinit(); }, () -> tab == idx));
        }
        addDrawableChild(new FlatButton(cx0, py + ph - 24, 120, 18, "Restore Defaults", this::restoreDefaults, () -> false));
        addDrawableChild(new FlatButton(cx1 - 80, py + ph - 24, 80, 18, "Done", this::close, () -> false));

        if (tab == 0) buildDashboard();
        else if (tab == 1) buildOptimizations();
        layoutRows();
    }

    private void reinit() { init(client, width, height); }

    private void buildDashboard() {
        Tier[] tiers = Tier.values();
        int bw = (cx1 - cx0 - 12) / 4;
        for (int i = 0; i < tiers.length; i++) {
            final Tier t = tiers[i];
            addDrawableChild(new FlatButton(cx0 + i * (bw + 4), cy0, bw, 18, t.label(),
                    () -> applyPreset(t), () -> c().preset == t));
        }
    }

    private void buildOptimizations() {
        int colW = (cx1 - cx0 - 4) / 2, xl = cx0, xr = cx0 + colW + 4, h = 20;
        row(toggle(xl, colW, h, "Celeron Power enabled", () -> c().enabled, v -> c().enabled = v),
            toggle(xr, colW, h, "Live FPS overlay", () -> c().overlay, v -> c().overlay = v));
        row(toggle(xl, colW, h, "Entity culling", () -> c().entityCulling, v -> c().entityCulling = v),
            slider(xr, colW, h, "Entity distance", 16, 192, 8, () -> c().entityDistance, v -> c().entityDistance = v, v -> v + " blocks"));
        row(slider(xl, colW, h, "Small entities", 8, 96, 4, () -> c().smallEntityDistance, v -> c().smallEntityDistance = v, v -> v + " blocks"),
            toggle(xr, colW, h, "Block-entity culling", () -> c().blockEntityCulling, v -> c().blockEntityCulling = v));
        row(slider(xl, colW, h, "Block-entity dist.", 16, 96, 4, () -> c().blockEntityDistance, v -> c().blockEntityDistance = v, v -> v + " blocks"),
            toggle(xr, colW, h, "Particle optimizer", () -> c().particleOptimizer, v -> c().particleOptimizer = v));
        row(slider(xl, colW, h, "Max particles", 200, 5000, 100, () -> c().particleMax, v -> c().particleMax = v, v -> String.valueOf(v)),
            slider(xr, colW, h, "Particle distance", 8, 48, 2, () -> c().particleDistance, v -> c().particleDistance = v, v -> v + " blocks"));
        row(toggle(xl, colW, h, "Adaptive render dist.", () -> c().adaptiveRenderDistance, v -> c().adaptiveRenderDistance = v),
            slider(xr, colW, h, "Target FPS", 30, 144, 5, () -> c().targetFps, v -> c().targetFps = v, v -> v + " fps"));
        row(slider(xl, colW, h, "Min render dist.", 2, 24, 1, () -> c().minRenderDistance, v -> c().minRenderDistance = v, v -> v + " chunks"),
            slider(xr, colW, h, "Max render dist.", 4, 32, 1, () -> c().maxRenderDistance, v -> c().maxRenderDistance = v, v -> v + " chunks"));
        row(slider(xl, colW, h, "FPS limit", 0, 240, 10, () -> c().fpsLimit, v -> c().fpsLimit = v, v -> v == 0 ? "Off" : v + " fps"),
            toggle(xr, colW, h, "Background FPS cap", () -> c().backgroundFpsCap, v -> c().backgroundFpsCap = v));
        row(toggle(xl, colW, h, "Lower worker priority", () -> c().threadPriorities, v -> { c().threadPriorities = v; com.celeronpower.ThreadTuner.tune(); }),
            null);
    }

    private FlatToggle toggle(int x, int w, int h, String label, BooleanSupplier g, Consumer<Boolean> s) {
        return new FlatToggle(x, 0, w, h, label, g, v -> { s.accept(v); c().validate(); });
    }

    private FlatSlider slider(int x, int w, int h, String label, int min, int max, int step,
                              IntSupplier g, IntConsumer s, IntFunction<String> fmt) {
        return new FlatSlider(x, 0, w, h, label, min, max, step, g, v -> { s.accept(v); c().validate(); }, fmt);
    }

    private void row(ClickableWidget a, ClickableWidget b) {
        ClickableWidget[] r = b == null ? new ClickableWidget[]{a} : new ClickableWidget[]{a, b};
        for (ClickableWidget w : r) addDrawableChild(w);
        rows.add(r);
    }

    private int visibleRows() { return Math.max(1, (cy1 - cy0) / ROW_H); }

    private void layoutRows() {
        int vis = visibleRows();
        scroll = MathHelper.clamp(scroll, 0, Math.max(0, rows.size() - vis));
        for (int r = 0; r < rows.size(); r++) {
            boolean show = r >= scroll && r < scroll + vis;
            int y = cy0 + (r - scroll) * ROW_H;
            for (ClickableWidget w : rows.get(r)) { w.setY(y); w.visible = show; w.active = show; }
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (tab == 1 && rows.size() > visibleRows()) {
            scroll -= (int) Math.signum(amount);
            layoutRows();
            return true;
        }
        return super.mouseScrolled(mx, my, amount);
    }

    // ---------------------------------------------------------------- actions

    private void applyPreset(Tier t) {
        Presets.apply(c(), t);
        VanillaOptions.apply(client.options, Presets.vanilla(t));
        CeleronPower.ADAPTIVE.reset();
        ConfigIO.save(c());
        setStatus("Applied " + t.label() + " (video options updated)");
    }

    private void restoreDefaults() {
        CeleronPower.cfg = Presets.defaults();
        ConfigIO.save(c());
        setStatus("Celeron Power settings restored to defaults (vanilla video options untouched)");
        reinit();
    }

    private void setStatus(String s) { status = s; statusUntil = System.currentTimeMillis() + 4000; }

    @Override public void close() { client.setScreen(parent); }
    @Override public void removed() { ConfigIO.save(c()); }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx);
        ctx.fill(px, py, px + pw, py + ph, Theme.BG);
        ctx.fillGradient(px, py, px + pw, py + 22, Theme.HEADER_TOP, Theme.HEADER_BOTTOM);
        ctx.fill(px, py + 22, px + pw, py + 23, Theme.ACCENT);
        ctx.drawBorder(px, py, pw, ph, Theme.BORDER);
        ctx.drawText(textRenderer, "CELERON", px + 8, py + 7, Theme.TEXT, true);
        ctx.drawText(textRenderer, "POWER", px + 8 + textRenderer.getWidth("CELERON "), py + 7, Theme.ACCENT, true);
        String ver = VERSION + "  |  MC 1.20.1";
        ctx.drawText(textRenderer, ver, px + pw - 8 - textRenderer.getWidth(ver), py + 7, Theme.DIM, false);

        if (tab == 0) drawDashboard(ctx);
        else if (tab == 1) drawScrollbar(ctx);
        else drawSystem(ctx);

        super.render(ctx, mx, my, delta);

        if (System.currentTimeMillis() < statusUntil) {
            ctx.drawCenteredTextWithShadow(textRenderer, status, px + pw / 2, py + ph - 20, Theme.WARN);
        }
    }

    private void drawScrollbar(DrawContext ctx) {
        int vis = visibleRows();
        if (rows.size() <= vis) return;
        int trackTop = cy0, trackH = vis * ROW_H - 4, x = cx1 + 3;
        ctx.fill(x, trackTop, x + 2, trackTop + trackH, Theme.CARD);
        int thumbH = Math.max(10, trackH * vis / rows.size());
        int thumbY = trackTop + (trackH - thumbH) * scroll / Math.max(1, rows.size() - vis);
        ctx.fill(x, thumbY, x + 2, thumbY + thumbH, Theme.ACCENT);
    }

    private void card(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, Theme.CARD);
        ctx.drawBorder(x, y, w, h, Theme.BORDER);
    }

    private void bar(DrawContext ctx, int x, int y, int w, double frac, int color) {
        frac = Math.max(0, Math.min(1, frac));
        ctx.fill(x, y, x + w, y + 5, 0xFF0E1218);
        ctx.fill(x, y, x + (int) (w * frac), y + 5, color);
    }

    private static int loadColor(double f) { return f < 0.6 ? Theme.GOOD : f < 0.85 ? Theme.WARN : Theme.BAD; }

    private void drawDashboard(DrawContext ctx) {
        FrameStats f = CeleronPower.FRAMES;
        int top = cy0 + 24, h = cy1 - top;
        int total = cx1 - cx0, leftW = total * 55 / 100, rightX = cx0 + leftW + 4, rightW = total - leftW - 4;
        card(ctx, cx0, top, leftW, h);
        card(ctx, rightX, top, rightW, h);

        // --- left card: FPS, frame-time graph, RAM, CPU
        int x = cx0 + 8, w = leftW - 16, y = top + 6;
        int fps = (int) Math.round(f.fps);
        int col = fps >= 60 ? Theme.GOOD : fps >= 30 ? Theme.WARN : Theme.BAD;
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.scale(2f, 2f, 1f);
        ctx.drawText(textRenderer, String.valueOf(fps), x / 2, y / 2, col, true);
        m.pop();
        ctx.drawText(textRenderer, "FPS", x + textRenderer.getWidth(String.valueOf(fps)) * 2 + 4, y + 8, Theme.DIM, false);
        String lim = c().fpsLimit > 0 ? "limit " + c().fpsLimit : "no limit";
        ctx.drawText(textRenderer, lim, x + w - textRenderer.getWidth(lim), y + 8, Theme.DIM, false);
        y += 20;
        ctx.drawText(textRenderer, String.format(Locale.ROOT, "%.1f ms | 1%% low %.0f | max %.0f ms | spikes %d",
                f.avgMs, f.low1Fps, f.maxMs, f.spikes), x, y, Theme.TEXT, false);
        y += 11;
        int gh = 32;
        ctx.fill(x, y, x + w, y + gh, 0xFF0E1218);
        float[] g = f.graph;
        int n = g.length;
        for (int i = 0; i < n; i++) {
            float ms = g[i];
            if (ms <= 0) continue;
            int bh = (int) Math.min(gh, ms / 50f * gh);
            int bx = x + i * w / n, bx2 = x + (i + 1) * w / n;
            int bc = ms <= 16.8f ? Theme.GOOD : ms <= 33.4f ? Theme.WARN : Theme.BAD;
            ctx.fill(bx, y + gh - Math.max(1, bh), Math.max(bx + 1, bx2), y + gh, bc);
        }
        ctx.fill(x, y + gh - (int) (16.7f / 50f * gh), x + w, y + gh - (int) (16.7f / 50f * gh) + 1, 0x80FFFFFF); // 60 fps line
        y += gh + 5;
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, alloc = rt.totalMemory() >> 20, max = rt.maxMemory() >> 20;
        ctx.drawText(textRenderer, "RAM " + used + " / " + max + " MB (heap, " + alloc + " allocated)", x, y, Theme.TEXT, false);
        bar(ctx, x, y + 10, w, (double) used / max, loadColor((double) used / max));
        y += 20;
        double cpu = CeleronPower.cpuProcess;
        ctx.drawText(textRenderer, "CPU (game) " + (cpu < 0 ? "n/a" : String.format(Locale.ROOT, "%.0f%%", cpu * 100))
                + "   system " + (CeleronPower.cpuSystem < 0 ? "n/a" : String.format(Locale.ROOT, "%.0f%%", CeleronPower.cpuSystem * 100)), x, y, Theme.TEXT, false);
        bar(ctx, x, y + 10, w, Math.max(0, cpu), loadColor(Math.max(0, cpu)));

        // --- right card: hardware, GC, suggestion
        int rx = rightX + 8, rw = rightW - 16, ry = top + 6;
        ry = section(ctx, "CPU", rx, ry);
        ry = line(ctx, SystemProbe.cpuName(), rx, ry, rw, Theme.TEXT);
        ry = line(ctx, Runtime.getRuntime().availableProcessors() + " logical cores", rx, ry, rw, Theme.DIM);
        ry = section(ctx, "GPU", rx, ry + 3);
        ry = line(ctx, CeleronPower.gpuRenderer, rx, ry, rw, Theme.TEXT);
        ry = line(ctx, "GPU load: not available from Java", rx, ry, rw, Theme.DIM);
        GcSampler gc = CeleronPower.GC;
        ry = section(ctx, "GARBAGE COLLECTION", rx, ry + 3);
        int gcCol = gc.timeSharePct > 5 ? Theme.BAD : gc.timeSharePct > 2 ? Theme.WARN : Theme.GOOD;
        ry = line(ctx, String.format(Locale.ROOT, "%.0f/min  %.1f%% time  ~%.0f ms avg", gc.perMinute, gc.timeSharePct, gc.avgPauseMs), rx, ry, rw, gcCol);
        Tier rec = CeleronPower.recommended;
        if (rec != null) {
            ry = section(ctx, "SUGGESTED PRESET", rx, ry + 3);
            line(ctx, rec.label() + (rec == c().preset ? "  (active)" : "  - tap it on the left"), rx, ry, rw, Theme.WARN);
        }
    }

    private int section(DrawContext ctx, String s, int x, int y) {
        ctx.drawText(textRenderer, s, x, y, Theme.ACCENT, false);
        return y + 10;
    }

    private int line(DrawContext ctx, String s, int x, int y, int w, int color) {
        ctx.drawText(textRenderer, textRenderer.trimToWidth(s == null ? "" : s, w), x, y, color, false);
        return y + 10;
    }

    private void drawSystem(DrawContext ctx) {
        int total = cx1 - cx0, colW = (total - 4) / 2, h = cy1 - cy0;
        card(ctx, cx0, cy0, colW, h);
        card(ctx, cx0 + colW + 4, cy0, colW, h);
        int x = cx0 + 8, w = colW - 16, y = cy0 + 6;

        y = section(ctx, "JAVA", x, y);
        Runtime rt = Runtime.getRuntime();
        y = line(ctx, "Java " + System.getProperty("java.version") + " | heap max " + (rt.maxMemory() >> 20) + " MB", x, y, w, Theme.TEXT);
        long phys = SystemProbe.physicalRamBytes();
        y = line(ctx, "System RAM: " + (phys > 0 ? (phys >> 20) + " MB" : "unknown"), x, y, w, Theme.TEXT);
        y = section(ctx, "CURRENT JVM FLAGS", x, y + 3);
        for (OrderedText t : textRenderer.wrapLines(Text.literal(jvmFlags.isEmpty() ? "(none reported)" : jvmFlags), w)) {
            if (y > cy0 + 56) break;
            ctx.drawText(textRenderer, t, x, y, Theme.DIM, false);
            y += 9;
        }
        y = Math.max(y, cy0 + 58);
        y = section(ctx, "SUGGESTED JVM ARGS (test them)", x, y);
        String rec = HardwareProfile.recommendedJvmArgs(phys, rt.availableProcessors());
        for (OrderedText t : textRenderer.wrapLines(Text.literal(rec), w)) {
            if (y > cy1 - 10) break;
            ctx.drawText(textRenderer, t, x, y, Theme.ACCENT2, false);
            y += 9;
        }

        int rx = cx0 + colW + 12, rw = colW - 16, ry = cy0 + 6;
        ry = section(ctx, "HOOK DIAGNOSTICS (this session)", rx, ry);
        ry = hook(ctx, "Frame profiler", Diag.frames, "frames", rx, ry, rw);
        ry = hook(ctx, "FPS limiter", Diag.fpsLimitCalls, "calls", rx, ry, rw);
        ry = hook(ctx, "Entity culling", Diag.entityChecks, "checked, " + Diag.entityCulled + " culled", rx, ry, rw);
        ry = hook(ctx, "Block entities", Diag.blockEntityChecks, "checked, " + Diag.blockEntityCulled + " culled", rx, ry, rw);
        ry = hook(ctx, "Particles", Diag.particleChecks, "checked, " + Diag.particleDropped + " dropped", rx, ry, rw);
        ry = line(ctx, "Adaptive RD changes: " + Diag.adaptiveChanges, rx, ry + 2, rw, Theme.TEXT);
        ry = line(ctx, "Threads re-prioritised: " + Diag.threadsTuned, rx, ry, rw, Theme.TEXT);
        ry = line(ctx, "A 0 count while in a world means that", rx, ry + 4, rw, Theme.DIM);
        line(ctx, "hook did not attach - see latest.log.", rx, ry, rw, Theme.DIM);
    }

    private int hook(DrawContext ctx, String name, long count, String unit, int x, int y, int w) {
        boolean live = count > 0;
        ctx.fill(x, y + 2, x + 4, y + 6, live ? Theme.GOOD : Theme.WARN);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(name + ": " + count + " " + unit, w - 8), x + 8, y, Theme.TEXT, false);
        return y + 10;
    }
}
