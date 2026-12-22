package com.illia.bellwardens.client.gui.hud;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.technique.voiceless.Silence;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Шкала відгону: дзвін, наповнений рідким світлом, поруч ранг, рівень і досвід. */
public final class ResonanceGauge {
    private static final ResourceLocation FRAME = Bellwardens.id("textures/gui/hud/bell.png");
    /** Дзвін Безголосого: обмотаний вовною, без язика. */
    private static final ResourceLocation MUTE_FRAME = Bellwardens.id("textures/gui/hud/bell_mute.png");
    private static final int SIZE = 34;
    /** Половина ширини порожнини для кожного рядка, як у текстурі bell.png. */
    private static final int[] PROFILE = {4, 5, 6, 7, 7, 8, 8, 8, 9, 9, 9, 9, 9, 10, 10, 10, 11, 12, 13, 14};
    private static final int CAVITY_TOP = 7;
    private static final int TEXT_WIDTH = 74;
    private static final float LOW = 0.2f;
    /** Тріщини на дзвоні: точки ламаних ліній, по чотири числа на відрізок. */
    private static final int[][] CRACKS = {{17, 10, 13, 15}, {13, 15, 18, 19}, {18, 19, 14, 26}, {20, 12, 24, 18}, {24, 18, 21, 24}};

    private static float shown = -1;

    private ResonanceGauge() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.player.isSpectator()
                || !ClientConfig.SHOW_HUD.get()) {
            return;
        }
        WardenData data = WardenData.get(minecraft.player);
        float target = data.energy() / data.maxEnergy();
        // Рівень рідини наздоганяє справжнє значення, тому витрати видно як плавний спад.
        shown = shown < 0 ? target : Mth.lerp(Math.min(1, delta.getRealtimeDeltaTicks() * 0.25f), shown, target);

        int x = graphics.guiWidth() / 2 + 98 + ClientConfig.HUD_X.get();
        int y = graphics.guiHeight() - SIZE - 3 + ClientConfig.HUD_Y.get();
        float time = ModShaders.seconds();
        boolean low = target < LOW || data.isExhausted();
        boolean blinkOff = low && !data.isVoiceless() && ClientConfig.FLASHING.get() && Mth.sin(time * 9) < -0.3f;

        renderCavity(graphics, x, y, data, time, blinkOff);
        RenderSystem.enableBlend();
        graphics.blit(data.isVoiceless() ? MUTE_FRAME : FRAME, x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
        if (low && !data.isVoiceless()) {
            int crack = blinkOff ? 0xFFB9573A : 0xFFFFD08A;
            for (int[] c : CRACKS) {
                Shapes.line(graphics, x + c[0], y + c[1], x + c[2], y + c[3], 0.8f, crack);
            }
        }
        String number = data.isExhausted()
                ? String.valueOf((data.exhaustedTicks() + 19) / 20)
                : String.valueOf((int) data.energy());
        graphics.drawString(minecraft.font, number, x + (SIZE - minecraft.font.width(number)) / 2 + 1, y + 17,
                data.isExhausted() ? 0xFF9A7A : 0xFFFFFF);
        if (x + SIZE + 4 + TEXT_WIDTH <= graphics.guiWidth()) {
            renderText(graphics, minecraft, data, x + SIZE + 4, y + 7);
        }
    }

    private static void renderCavity(GuiGraphics graphics, int x, int y, WardenData data, float time, boolean dim) {
        int rows = PROFILE.length;
        int liquid = data.isExhausted() ? 0x59635F : data.attunement() == null ? 0xF0A73C : data.attunement().color();
        int bright = data.isExhausted() ? 0x7D8883 : data.attunement() == null ? 0xFFE0A0 : 0xE8F6EC;
        float speed = data.isVoiceless() ? 0.8f : data.isReinforcing() ? 9 : 3;
        float top = rows * (1 - shown);
        for (int row = 0; row < rows; row++) {
            int half = PROFILE[row];
            int rowY = y + CAVITY_TOP + row;
            graphics.fill(x + 17 - half, rowY, x + 17 + half, rowY + 1, 0xB0101A1C);
        }
        for (int column = -14; column < 14; column++) {
            float wave = Mth.sin(time * speed + column * 0.45f) * 0.9f + Mth.sin(time * speed * 0.6f - column * 0.8f) * 0.6f;
            int surface = shown <= 0.005f ? rows : Mth.clamp(Math.round(top + wave), 0, rows);
            for (int row = surface; row < rows; row++) {
                int half = PROFILE[row];
                if (column < -half || column >= half) {
                    continue;
                }
                float depth = (float) (row - surface) / rows;
                int color = row == surface ? bright : Shapes.alpha(liquid, 1) & 0xFFFFFF;
                float alpha = (dim ? 0.35f : 0.95f) - depth * 0.35f;
                int px = x + 17 + column;
                int py = y + CAVITY_TOP + row;
                graphics.fill(px, py, px + 1, py + 1, Shapes.alpha(color, alpha));
            }
        }
        // Бульбашки світла: у стані підсилення їх більше й вони швидші.
        int bubbles = data.isReinforcing() ? 7 : 3;
        for (int i = 0; i < bubbles; i++) {
            float phase = Mth.frac(time * speed * 0.09f + i * 0.37f);
            int row = (int) (rows - 1 - phase * rows);
            int column = (int) (Mth.sin(i * 2.4f) * 7);
            if (row > top + 1 && Math.abs(column) < PROFILE[row]) {
                graphics.fill(x + 17 + column, y + CAVITY_TOP + row, x + 18 + column, y + CAVITY_TOP + row + 1, 0xC0FFF3D0);
            }
        }
    }

    private static void renderText(GuiGraphics graphics, Minecraft minecraft, WardenData data, int x, int y) {
        graphics.drawString(minecraft.font, data.isVoiceless() ? Silence.degreeName(Silence.degree(data.hushes())) : data.rank().displayName(), x, y,
                data.isVoiceless() ? 0xF2EADA : 0xF0C98A);
        graphics.drawString(minecraft.font, Component.translatable("hud.bellwardens.level", data.level()), x, y + 10, 0xBFD8CC);
        int width = 50;
        int filled = Math.round(width * Mth.clamp((float) data.xp() / data.xpForNextLevel(), 0, 1));
        graphics.fill(x, y + 21, x + width, y + 23, 0xB0101A1C);
        graphics.fill(x, y + 21, x + filled, y + 23, 0xFF6FD0B0);
    }
}
