package com.illia.bellwardens.client.combat;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.combat.Finisher;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.network.BeatPayload;
import com.illia.bellwardens.network.BreathPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Індикатори біля прицілу: язик дзвона для удару в такт, насічки комбо, коло подиху. */
public final class CombatHud {
    private static final int AMBER = 0xF0B04E;
    private static final int PATINA = 0x86BEA8;
    private static final int BIRCH = 0xDDF3E4;
    private static final float RADIUS = 15;

    private CombatHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.player.isSpectator()) {
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        float x = graphics.guiWidth() / 2f;
        float y = graphics.guiHeight() / 2f;
        if (ClientCombat.beat() != null) {
            renderBeat(graphics, x, y, ClientCombat.beat(), ClientCombat.beatAge(partialTick));
        }
        if (ClientCombat.result() != null) {
            renderResult(graphics, minecraft.font, x, y, ClientCombat.result(), ClientCombat.resultAge(partialTick));
        }
        renderCombo(graphics, minecraft.font, (int) x, (int) y + 24, partialTick);
        if (ClientCombat.breath() != null) {
            renderBreath(graphics, x, y + 38, ClientCombat.breath(), ClientCombat.breathAge(partialTick));
        }
    }

    /** Язик проходить низом дзвона від лівої стінки до правої. Стінка спалахує, коли треба тиснути. */
    private static void renderBeat(GuiGraphics graphics, float x, float y, BeatPayload beat, float age) {
        boolean open = age >= beat.contact() - 1 && age < beat.contact() - 1 + beat.window();
        arc(graphics, x, y, RADIUS, 0, Mth.PI, 1, Shapes.alpha(PATINA, 0.45f));
        arc(graphics, x, y, RADIUS + (open ? 1 : 0), -0.35f, 0.35f, open ? 4 : 2, open ? 0xFFFFE3A6 : Shapes.alpha(AMBER, 0.8f));
        float swing = Mth.clamp(age / beat.contact(), 0, 1);
        float angle = Mth.PI * (1 - swing * swing);
        // Після удару об стінку язик відскакує назад.
        if (age > beat.contact()) {
            angle = 0.12f * (age - beat.contact());
        }
        float cx = x + Mth.cos(angle) * (RADIUS - 3);
        float cy = y + Mth.sin(angle) * (RADIUS - 3);
        Shapes.line(graphics, x + Mth.cos(angle) * 5, y + Mth.sin(angle) * 5, cx, cy, 1, Shapes.alpha(AMBER, 0.7f));
        Shapes.ring(graphics, cx, cy, 0, open ? 3.2f : 2.4f, open ? 0xFFFFF3D0 : Shapes.alpha(AMBER, 1));
    }

    private static void renderResult(GuiGraphics graphics, Font font, float x, float y, BeatPayload result, float age) {
        float t = Mth.clamp(age / ClientCombat.RESULT_TICKS, 0, 1);
        float fade = (1 - t) * (1 - t);
        if (result.kind() == BeatPayload.Kind.MISS) {
            // Глухий удар: дуга просідає й сіріє.
            arc(graphics, x, y + 10 * t, RADIUS, 0.3f, Mth.PI - 0.3f, 1, Shapes.alpha(0x8A8F8C, fade));
            return;
        }
        boolean full = result.kind() == BeatPayload.Kind.FULL;
        float reach = !ClientConfig.FLASHING.get() ? 12 : full ? graphics.guiWidth() * 0.6f : 40 + 14 * result.peal();
        for (int i = 0; i < (full ? 3 : 2); i++) {
            float radius = RADIUS + reach * (1 - (1 - t) * (1 - t)) * (1 - 0.22f * i);
            Shapes.ring(graphics, x, y, radius, radius + (full ? 3 : 1.6f), Shapes.alpha(i % 2 == 0 ? AMBER : PATINA, 0.7f * fade));
        }
        if (fade > 0.05f) {
            Component label = full ? Component.translatable("beat.bellwardens.full") : Component.translatable("beat.bellwardens.peal", result.peal());
            int color = Shapes.alpha(full ? 0xFFE3A6 : 0xF0C98A, Mth.clamp(fade * 1.6f, 0.05f, 1));
            if (full) {
                graphics.drawCenteredString(font, label, (int) x, (int) y - 34, color);
            } else {
                graphics.drawString(font, label, (int) (x + RADIUS + 7), (int) y - 4, color);
            }
        }
    }

    /** Насічка за кожен удар і назва завершення, яке зараз дасть права кнопка. */
    private static void renderCombo(GuiGraphics graphics, Font font, int x, int y, float partialTick) {
        int hits = ClientCombat.comboHits();
        Finisher finished = ClientCombat.finished();
        if (hits == 0) {
            if (finished != null) {
                graphics.drawCenteredString(font, finished.displayName(), x, y + 8, 0xFFFFE3A6);
            }
            return;
        }
        int total = Finisher.GREAT_TOLL.hits;
        int left = x - (total * 6 - 3) / 2;
        for (int i = 0; i < total; i++) {
            boolean lit = i < hits;
            graphics.fill(left + i * 6, y + (lit ? 0 : 2), left + i * 6 + 3, y + 6, lit ? 0xFFF0B04E : 0x80506058);
        }
        int width = Math.round((total * 6 - 3) * ClientCombat.comboTime(partialTick));
        graphics.fill(left, y + 8, left + width, y + 9, 0xB086BEA8);
        Finisher next = Finisher.forHits(hits);
        if (next != null) {
            Component hint = Component.translatable("combo.bellwardens.hint", next.displayName());
            graphics.pose().pushPose();
            graphics.pose().translate(x, y + 12, 0);
            graphics.pose().scale(0.75f, 0.75f, 1);
            graphics.drawCenteredString(font, hint, 0, 0, 0xD0BFD8CC);
            graphics.pose().popPose();
        }
    }

    /** Коло росте на вдиху. Крапки під ним показують, котрий це подих. */
    private static void renderBreath(GuiGraphics graphics, float x, float y, BreathPayload breath, float age) {
        float inhale = Mth.clamp(age / SecondBreath.BREATH_TICKS, 0, 1);
        float radius = 4 + 9 * Mth.sin(inhale * Mth.HALF_PI);
        Shapes.ring(graphics, x, y, 0, radius, Shapes.alpha(BIRCH, 0.10f + 0.15f * inhale));
        Shapes.ring(graphics, x, y, radius, radius + 1.4f, Shapes.alpha(BIRCH, 0.85f));
        Shapes.ring(graphics, x, y, 13, 13.6f, Shapes.alpha(PATINA, 0.5f));
        for (int i = 0; i < breath.total(); i++) {
            float px = x + (i - (breath.total() - 1) / 2f) * 8;
            Shapes.ring(graphics, px, y + 20, 0, 2, i < breath.index() ? 0xFFF0B04E : 0x80506058);
        }
    }

    /** Дуга з коротких відрізків. Кути в радіанах, нуль праворуч, далі за годинниковою стрілкою. */
    private static void arc(GuiGraphics graphics, float x, float y, float radius, float from, float to, float width, int color) {
        int steps = Math.max(3, Mth.ceil((to - from) * 6));
        for (int i = 0; i < steps; i++) {
            float a = Mth.lerp((float) i / steps, from, to);
            float b = Mth.lerp((i + 1f) / steps, from, to);
            Shapes.line(graphics, x + Mth.cos(a) * radius, y + Mth.sin(a) * radius, x + Mth.cos(b) * radius, y + Mth.sin(b) * radius, width, color);
        }
    }
}
