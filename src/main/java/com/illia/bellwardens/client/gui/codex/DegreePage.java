package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.technique.voiceless.Silence;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Та сама вкладка в Безголосого: слова він не дає, зате сходить ступенями тиші. */
final class DegreePage implements CodexPage {
    private static final int ROW = 17;

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        Component lore = Component.translatable("codex.bellwardens.degrees.lore");
        graphics.drawWordWrap(font, lore, area.x(), area.y(), area.width(), INK);
        int y = area.y() + font.wordWrapHeight(lore, area.width()) + 7;
        int reached = Silence.degree(data.hushes());
        for (int degree = 1; degree <= Silence.degrees(); degree++) {
            int needed = Silence.needed(degree);
            boolean open = degree <= reached;
            int color = open ? ACCENT : FADED;
            graphics.fill(area.x(), y - 3, area.x() + area.width(), y + ROW - 5, open ? 0x30FFF4DC : 0x12000000);
            // Дзвін, який щоступеня дедалі глибше ховається у вату.
            for (int i = 0; i < Silence.degrees(); i++) {
                graphics.fill(area.x() + 3 + i * 4, y, area.x() + 6 + i * 4, y + 7, i < degree ? 0xFF000000 | (open ? 0xF2EADA : 0xB9AE98) : 0x20000000);
            }
            graphics.drawString(font, Silence.degreeName(degree), area.x() + 28, y, color, false);
            String count = Math.min(data.hushes(), needed) + " / " + needed;
            graphics.drawString(font, count, area.x() + area.width() - font.width(count) - 4, y, color, false);
            y += ROW;
        }
        Component bonus = Component.translatable("codex.bellwardens.degrees.bonus", reached * 12, Math.round(reached * Silence.POWER * 100));
        graphics.drawString(font, bonus, area.x(), area.y() + area.height() - 9, INK, false);
    }
}
