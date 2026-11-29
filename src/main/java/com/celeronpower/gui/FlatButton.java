package com.celeronpower.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;

/** Flat button; `highlighted` paints it in the accent colour (active tab / active preset). */
final class FlatButton extends ClickableWidget {
    private final Runnable action;
    private final BooleanSupplier highlighted;

    FlatButton(int x, int y, int w, int h, String label, Runnable action, BooleanSupplier highlighted) {
        super(x, y, w, h, Text.literal(label));
        this.action = action;
        this.highlighted = highlighted;
    }

    @Override
    public void onClick(double mouseX, double mouseY) { action.run(); }

    @Override
    public void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean on = highlighted.getAsBoolean();
        boolean hov = isHovered();
        int bg = on ? Theme.ACCENT : hov ? Theme.CARD_HOVER : Theme.CARD;
        ctx.fill(getX(), getY(), getX() + width, getY() + height, bg);
        if (!on) ctx.drawBorder(getX(), getY(), width, height, hov ? Theme.ACCENT : Theme.BORDER);
        ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                getX() + width / 2, getY() + (height - 8) / 2, on ? Theme.ON_ACCENT : Theme.TEXT);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) { appendDefaultNarrations(builder); }
}
