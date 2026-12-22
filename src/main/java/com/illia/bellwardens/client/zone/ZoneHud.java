package com.illia.bellwardens.client.zone;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.network.ZoneStatePayload;
import com.illia.bellwardens.world.zone.QuietZone;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Стан тиші ліворуч угорі: дзвони, нитка гомону, що тремтить дедалі дужче, і сплячі люди під час ночі. */
public final class ZoneHud {
    private static final int WIDTH = 104;

    private ZoneHud() {}

    /** Малює стан тиші й повертає висоту, яку він зайняв. */
    public static int render(GuiGraphics graphics, Font font, int x, int y, float time) {
        ZoneStatePayload state = ClientZone.state();
        if (state == null || !ClientZone.isInside()) {
            return 0;
        }
        int height = state.isNight() ? 46 : 36;
        Component title = Component.translatable(state.isNight() ? "zone.bellwardens.night" : "zone.bellwardens.name");
        Component sleepers = Component.translatable("zone.bellwardens.dreaming", state.dreaming(), state.lost());
        int width = Math.max(WIDTH, font.width(title) + 16 + state.bells() * 10);
        if (state.isNight()) {
            width = Math.max(width, font.width(sleepers) + 12);
        }
        graphics.fillGradient(x, y, x + width, y + height, 0xB0182224, 0x70182224);
        graphics.fill(x, y, x + 1, y + height, 0xFFD6E0E0);
        graphics.drawString(font, title, x + 6, y + 4, 0xE6ECEA);
        for (int i = 0; i < state.bells(); i++) {
            bell(graphics, x + width - 10 - i * 10, y + 4, i < state.freed());
        }
        thread(graphics, x + 6, y + 23, width - 12, ClientZone.noise() / QuietZone.LOUD, time);
        if (state.isNight()) {
            graphics.drawString(font, sleepers, x + 6, y + 35, state.lost() > 0 ? 0xE8A890 : 0xBFD0D8);
        }
        return height + 4;
    }

    /** Дзвоник: сірий клубок, поки обмотаний, і бурштиновий, коли вільний. */
    private static void bell(GuiGraphics graphics, int x, int y, boolean free) {
        int color = free ? 0xFFF0B04E : 0xFF8E9A9A;
        graphics.fill(x + 2, y, x + 5, y + 2, color);
        graphics.fill(x + 1, y + 2, x + 6, y + 5, color);
        graphics.fill(x, y + 5, x + 7, y + 7, color);
        if (free) {
            graphics.fill(x + 3, y + 7, x + 4, y + 9, 0xFFFFE0A0);
        } else {
            graphics.fill(x, y + 3, x + 7, y + 4, 0xFFD8E0E0);
        }
    }

    /** Нитка гомону: рівна в тиші, а перед тим, як хтось прийде, аж тріпоче. */
    private static void thread(GuiGraphics graphics, int x, int y, int length, float loud, float time) {
        int color = loud > 0.75f ? 0xFFE0705A : loud > 0.4f ? 0xFFE8B45C : 0xFF86BEA8;
        float swing = 0.4f + 5.5f * loud;
        float last = 0;
        for (int i = 0; i < length; i += 2) {
            float level = Mth.sin(i * 0.55f + time * 0.9f) * Mth.sin(i * 0.13f - time * 0.21f) * swing;
            boolean lit = i <= length * loud;
            if (i > 0) {
                Shapes.line(graphics, x + i - 2, y + last, x + i, y + level, 1.4f, lit ? color : 0x70D6E0E0);
            }
            last = level;
        }
    }
}
