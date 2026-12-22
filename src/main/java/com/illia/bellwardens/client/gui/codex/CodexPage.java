package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.data.WardenData;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Одна вкладка кодексу. Координати area задають місце для вмісту всередині сувою. */
interface CodexPage {
    int INK = 0xFF2B2A24;
    int FADED = 0xFF7A6B52;
    int ACCENT = 0xFF8A3E12;

    record Area(int x, int y, int width, int height) {}

    void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY);

    /** Повертає true, якщо сторінка обробила натискання. */
    default boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        return false;
    }
}
