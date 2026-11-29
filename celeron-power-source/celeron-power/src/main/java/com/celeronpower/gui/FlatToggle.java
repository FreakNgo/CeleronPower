package com.celeronpower.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

final class FlatToggle extends ClickableWidget {
    private final String label;
    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;

    FlatToggle(int x, int y, int w, int h, String label, BooleanSupplier getter, Consumer<Boolean> setter) {
        super(x, y, w, h, Text.literal(label));
        this.label = label; this.getter = getter; this.setter = setter;
    }

    @Override
    public void onClick(double mouseX, double mouseY) { setter.accept(!getter.getAsBoolean()); }

    @Override
    public void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean on = getter.getAsBoolean();
        boolean hov = isHovered();
        int x = getX(), y = getY();
        ctx.fill(x, y, x + width, y + height, hov ? Theme.CARD_HOVER : Theme.CARD);
        ctx.drawBorder(x, y, width, height, hov ? Theme.ACCENT : Theme.BORDER);
        var tr = MinecraftClient.getInstance().textRenderer;
        ctx.drawText(tr, label, x + 6, y + (height - 8) / 2, Theme.TEXT, false);
        int pw = 22, ph = 10, px = x + width - pw - 6, py = y + (height - ph) / 2;
        ctx.fill(px, py, px + pw, py + ph, on ? Theme.ACCENT : 0xFF3A4454);
        int kx = on ? px + pw - ph + 1 : px + 1;
        ctx.fill(kx, py + 1, kx + ph - 2, py + ph - 1, on ? Theme.ON_ACCENT : Theme.DIM);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) { appendDefaultNarrations(builder); }
}
