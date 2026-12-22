package com.illia.bellwardens.client.gui.hud;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowBook;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Бирки обітниць над здібностями: три пасма мотузки, блимання, коли слово під загрозою, і тінь порушеного слова. */
public final class VowHud {
    private static final int CELL = 18;

    private VowHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.player.isSpectator() || !ClientConfig.SHOW_HUD.get()) {
            return;
        }
        VowBook book = WardenData.get(minecraft.player).vows();
        int x = Math.min(graphics.guiWidth() / 2 + 100, graphics.guiWidth() - AbilityBar.QUICK_SLOTS * CELL - 7) + ClientConfig.HUD_X.get();
        int y = graphics.guiHeight() - 92 + ClientConfig.HUD_Y.get();
        float time = ModShaders.seconds();
        for (Vow vow : Vow.values()) {
            VowBook.Held held = book.get(vow);
            if (held != null) {
                renderTag(graphics, vow, held, x, y, time);
                x += CELL;
            }
        }
        for (Vow vow : book.broken()) {
            int shake = Math.round(Mth.sin(time * 23 + vow.ordinal()) * 1.2f);
            graphics.fill(x, y, x + 16, y + 15, 0xC0201A18);
            Shapes.notchGlyph(graphics, x + 5 + shake, y + 2, vow.ordinal() + 80, 0xFFB0A898);
            Shapes.line(graphics, x + 2, y + 13, x + 14, y + 2, 1.2f, 0xFFB0452E);
            x += CELL;
        }
    }

    private static void renderTag(GuiGraphics graphics, Vow vow, VowBook.Held held, int x, int y, float time) {
        boolean alarm = held.danger() && (!ClientConfig.FLASHING.get() || Mth.sin(time * 8) > 0);
        graphics.fill(x, y, x + 16, y + 15, alarm ? 0xE07A2A16 : 0xA0142022);
        Shapes.notchGlyph(graphics, x + 5, y + 1, vow.ordinal() + 80, 0xFF000000 | vow.color());
        for (int strand = 0; strand < VowBook.STRANDS; strand++) {
            int left = x + 2 + strand * 4;
            graphics.fill(left, y + 12, left + 3, y + 14, strand < held.strands() ? 0xFFE0B878 : 0xFF4A3A30);
        }
        if (vow.isDaily() && held.done()) {
            graphics.fill(x + 13, y + 1, x + 15, y + 3, 0xFF6FD0B0);
        }
    }
}
