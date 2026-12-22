package com.illia.bellwardens.client.gui.ritual;

import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.network.ChooseAttunementPayload;
import com.illia.bellwardens.technique.Attunement;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Прощання з голосом: великий дзвін, якому обмотують язик. Утримати кнопку миші, доки вовна не закриє його весь. */
public final class VoicelessScreen extends Screen {
    private static final float HOLD_SECONDS = 2.5f;
    private static final int COLUMN = 118;
    /** Половина ширини дзвона для кожного рядка. */
    private static final int[] BELL = {5, 9, 12, 14, 16, 17, 18, 19, 20, 20, 21, 21, 22, 22, 23, 23, 24, 25, 26, 28, 31, 34};
    private static final int SCALE = 3;

    private float held;
    private boolean pressing;

    private VoicelessScreen() {
        super(Component.translatable("ritual.bellwardens.silence.title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new VoicelessScreen());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        float step = minecraft.getTimer().getRealtimeDeltaTicks() / 20 / HOLD_SECONDS;
        held = Mth.clamp(held + (pressing ? step : -step * 2), 0, 1);
        int cx = width / 2;
        int top = height / 2 - BELL.length * SCALE / 2 - 6;
        renderBell(graphics, cx, top);
        graphics.drawCenteredString(font, title, cx, Math.max(6, top - 26), 0xF2EADA);
        column(graphics, "lose", cx - 134 - COLUMN / 2, top, 0xE09A7A);
        column(graphics, "gain", cx + 134 - COLUMN / 2, top, 0xCFE0D4);
        graphics.drawCenteredString(font, Component.translatable("ritual.bellwardens.silence.hold"), cx, top + BELL.length * SCALE + 32, 0xBFD8CC);
        graphics.fill(cx - 50, top + BELL.length * SCALE + 46, cx + 50, top + BELL.length * SCALE + 49, 0x90101A1C);
        graphics.fill(cx - 50, top + BELL.length * SCALE + 46, cx - 50 + Math.round(100 * held), top + BELL.length * SCALE + 49, 0xFFF2EADA);
        if (held >= 1) {
            PacketDistributor.sendToServer(new ChooseAttunementPayload(Attunement.VOICELESS));
            onClose();
        }
    }

    private void column(GuiGraphics graphics, String key, int x, int y, int color) {
        graphics.drawString(font, Component.translatable("ritual.bellwardens.silence." + key), x, y, color);
        int line = y + 14;
        for (int i = 1; i <= 3; i++) {
            for (FormattedCharSequence part : font.split(Component.translatable("ritual.bellwardens.silence." + key + "." + i), COLUMN)) {
                graphics.drawString(font, part, x, line, 0xE8E4D8);
                line += 10;
            }
            line += 4;
        }
    }

    /** Мідний дзвін хитається дедалі слабше, а вовна вкриває його знизу вгору. */
    private void renderBell(GuiGraphics graphics, int cx, int top) {
        float sway = Mth.sin(ModShaders.seconds() * 3) * 5 * (1 - held);
        graphics.pose().pushPose();
        graphics.pose().translate(cx, top, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(sway));
        graphics.fill(-3, -10, 3, 0, 0xFF5A4630);
        for (int row = 0; row < BELL.length; row++) {
            int half = BELL[row] * SCALE / 2;
            boolean wrapped = BELL.length - row <= BELL.length * held;
            for (int cell = -half; cell < half; cell += SCALE) {
                float shade = 0.72f + 0.28f * Mth.cos((float) cell / half * 1.5f - 0.5f);
                int noise = (cell * 31 + row * 17) & 15;
                int color = wrapped ? tone(0xF0E8D8, shade - (row + cell / SCALE & 1) * 0.06f - noise * 0.004f)
                        : tone(noise < 4 ? 0x7FC2A4 : 0x5FA68C, shade);
                graphics.fill(cell, row * SCALE, cell + SCALE, row * SCALE + SCALE, color);
            }
        }
        int tongue = BELL.length * SCALE;
        graphics.fill(-2, tongue, 2, tongue + 8, held > 0.05f ? 0xFFE4DCCA : 0xFFB98A48);
        graphics.fill(-4, tongue + 6, 4, tongue + 13, held > 0.05f ? 0xFFF2EADA : 0xFFD8A658);
        graphics.pose().popPose();
    }

    private static int tone(int color, float shade) {
        int r = Mth.clamp((int) ((color >> 16 & 255) * shade), 0, 255);
        int g = Mth.clamp((int) ((color >> 8 & 255) * shade), 0, 255);
        int b = Mth.clamp((int) ((color & 255) * shade), 0, 255);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        pressing = button == 0;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        pressing = false;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
