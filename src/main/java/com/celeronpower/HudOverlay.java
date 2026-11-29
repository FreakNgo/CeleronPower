package com.celeronpower;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class HudOverlay {
    private HudOverlay() {}

    public static void register() { HudRenderCallback.EVENT.register(HudOverlay::render); }

    private static void render(DrawContext ctx, float tickDelta) {
        if (!CeleronPower.cfg.overlay) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.options.debugEnabled) return;
        String[] lines = CeleronPower.overlayLines;
        int w = 0;
        for (String l : lines) w = Math.max(w, mc.textRenderer.getWidth(l));
        ctx.fill(2, 2, w + 8, 6 + lines.length * 10, 0x90000000);
        int y = 4;
        for (String l : lines) { ctx.drawTextWithShadow(mc.textRenderer, l, 5, y, 0xFFE8ECF2); y += 10; }
    }
}
