package com.illia.bellwardens.client.expanse;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;

/** Темна вода замість стандартного «Завантаження місцевості», поки обшир забирає або відпускає гравця. */
public final class ExpanseTravelScreen extends ReceivingLevelScreen {
    public ExpanseTravelScreen(BooleanSupplier levelReceived, Reason reason) {
        super(levelReceived, reason);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        ExpanseCinematic.renderTitle(graphics);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, height, 0xFF0E3A40, 0xFF04100F);
    }
}
