package com.celeronpower.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

final class FlatSlider extends ClickableWidget {
    private final String label;
    private final int min, max, step;
    private final IntSupplier getter;
    private final IntConsumer setter;
    private final IntFunction<String> fmt;

    FlatSlider(int x, int y, int w, int h, String label, int min, int max, int step,
               IntSupplier getter, IntConsumer setter, IntFunction<String> fmt) {
        super(x, y, w, h, Text.literal(label));
        this.label = label; this.min = min; this.max = max; this.step = step;
        this.getter = getter; this.setter = setter; this.fmt = fmt;
    }

    private void fromMouse(double mouseX) {
        double t = (mouseX - (getX() + 2)) / (double) (width - 4);
        t = Math.max(0, Math.min(1, t));
        int v = min + (int) Math.round(t * (max - min) / step) * step;
        v = Math.max(min, Math.min(max, v));
        if (v != getter.getAsInt()) setter.accept(v);
    }

    @Override public void onClick(double mouseX, double mouseY) { fromMouse(mouseX); }
    @Override public void onDrag(double mouseX, double mouseY, double dx, double dy) { fromMouse(mouseX); }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (isFocused() && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT)) {
            int v = getter.getAsInt() + (key == GLFW.GLFW_KEY_LEFT ? -step : step);
            setter.accept(Math.max(min, Math.min(max, v)));
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean hov = isHovered();
        int x = getX(), y = getY(), v = getter.getAsInt();
        ctx.fill(x, y, x + width, y + height, hov ? Theme.CARD_HOVER : Theme.CARD);
        int fillW = (int) ((width - 2) * (v - min) / (double) Math.max(1, max - min));
        ctx.fill(x + 1, y + 1, x + 1 + fillW, y + height - 1, Theme.ACCENT_DIM);
        ctx.fill(x + 1 + fillW, y + 1, x + 3 + fillW, y + height - 1, Theme.ACCENT);
        ctx.drawBorder(x, y, width, height, hov ? Theme.ACCENT : Theme.BORDER);
        var tr = MinecraftClient.getInstance().textRenderer;
        int ty = y + (height - 8) / 2;
        ctx.drawText(tr, label, x + 6, ty, Theme.TEXT, false);
        String val = fmt.apply(v);
        ctx.drawText(tr, val, x + width - 6 - tr.getWidth(val), ty, Theme.ACCENT2, false);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) { appendDefaultNarrations(builder); }
}
