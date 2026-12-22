package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.technique.voiceless.Silence;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Вкладка «Стан»: об'ємна постать гравця з аурою та всі характеристики. */
final class StatsPage implements CodexPage {
    private static final int FIGURE_WIDTH = 96;

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        int x = area.x();
        int y = area.y();
        graphics.fill(x, y, x + FIGURE_WIDTH, y + area.height(), 0xD0142022);
        renderAura(graphics, x + FIGURE_WIDTH / 2f, y + area.height() * 0.55f, data);
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 2, y + 6, x + FIGURE_WIDTH - 2,
                y + area.height() - 6, 52, 0.0625f, mouseX, mouseY, Minecraft.getInstance().player);

        int left = x + FIGURE_WIDTH + 12;
        int right = area.x() + area.width();
        graphics.pose().pushPose();
        graphics.pose().translate(left, y + 1, 0);
        graphics.pose().scale(1.5f, 1.5f, 1);
        graphics.drawString(font, title(data), 0, 0, ACCENT, false);
        graphics.pose().popPose();

        int row = y + 22;
        row = line(graphics, font, "level", String.valueOf(data.level()), left, right, row);
        row = line(graphics, font, "xp", data.xp() + " / " + data.xpForNextLevel(), left, right, row);
        boolean voiceless = data.isVoiceless();
        row = line(graphics, font, voiceless ? "silence" : "energy", number(data.energy()) + " / " + number(data.maxEnergy()), left, right, row);
        row = line(graphics, font, voiceless ? "stillness" : "regen", number(data.regenPerSecond()), left, right, row);
        row = voiceless ? line(graphics, font, "hushes", String.valueOf(data.hushes()), left, right, row)
                : line(graphics, font, "control", Math.round(data.control() * 100) + "%", left, right, row);
        row = line(graphics, font, "output", "×" + number(data.output()), left, right, row);
        row = line(graphics, font, "points", String.valueOf(data.skills().points()), left, right, row);
        if (voiceless && !data.hasSecondBreath()) {
            // Друге дихання прокидається, коли мовчить відгін, а в Безголосого його немає.
            return;
        }
        String breath = data.hasSecondBreath()
                ? Component.translatable("codex.bellwardens.breaths", SecondBreath.breaths(data.rank())).getString()
                : Component.translatable("codex.bellwardens.silent_kills", data.silentKills(), ServerConfig.BREATH_KILLS.get()).getString();
        line(graphics, font, "second_breath", breath, left, right, row);
    }

    private static Component title(WardenData data) {
        int degree = Silence.degree(data.hushes());
        return !data.isVoiceless() ? data.rank().displayName() : Silence.degreeName(degree);
    }

    /** Кола звуку за спиною: з рангом їх більшає, а підсилення робить їх яскравішими. */
    private static void renderAura(GuiGraphics graphics, float cx, float cy, WardenData data) {
        if (data.isVoiceless()) {
            return;
        }
        float time = ModShaders.seconds();
        int rings = 2 + data.rank().ordinal();
        float strength = data.isExhausted() ? 0.12f : 0.45f;
        for (int i = 0; i < rings; i++) {
            float phase = Mth.frac(time * 0.25f + (float) i / rings);
            float radius = 8 + phase * 36;
            Shapes.ring(graphics, cx, cy, radius, radius + 1.5f,
                    Shapes.alpha(i % 2 == 0 ? 0xF0B04E : 0x6FD0B0, (1 - phase) * strength));
        }
    }

    private static int line(GuiGraphics graphics, Font font, String key, String value, int left, int right, int y) {
        graphics.drawString(font, Component.translatable("codex.bellwardens.stat." + key), left, y, INK, false);
        graphics.drawString(font, value, right - font.width(value), y, ACCENT, false);
        graphics.fill(left, y + 10, right, y + 11, 0x25000000);
        return y + 15;
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, value >= 100 ? "%.0f" : "%.1f", value);
    }
}
