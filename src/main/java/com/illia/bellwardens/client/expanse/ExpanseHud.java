package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.expanse.ExpanseTypes;
import com.illia.bellwardens.expanse.SmallCircle;
import com.illia.bellwardens.network.ExpanseStatePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Стан обширу вгорі екрана: час, міцність межі, підказка про ритм або перетягування під час зіткнення. */
public final class ExpanseHud {
    private static final int WIDTH = 182;
    private static final int AMBER = 0xF0B04E;
    /** За скільки тіків до удару з'являється кільце контрхвилі. */
    private static final int RING_TICKS = 40;

    private ExpanseHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        ExpanseStatePayload state = ClientExpanse.state();
        if (state == null || ExpanseCinematic.isTitleShown() || minecraft.options.hideGui) {
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        int x = (graphics.guiWidth() - WIDTH) / 2;
        if (state.balance() >= 0) {
            renderClash(graphics, minecraft.font, state, x, partialTick);
        } else {
            renderTime(graphics, minecraft.font, state, x, partialTick);
        }
    }

    private static void renderTime(GuiGraphics graphics, Font font, ExpanseStatePayload state, int x, float partialTick) {
        int color = state.attunement().color();
        float left = ClientExpanse.timeLeft();
        graphics.drawString(font, state.attunement().expanseName(), x, 6, 0xF0C98A);
        String seconds = Component.translatable("expanse.bellwardens.seconds", Mth.ceil(left / 20)).getString();
        graphics.drawString(font, seconds, x + WIDTH - font.width(seconds), 6, 0xBFD8CC);
        bar(graphics, x, 17, 5, left / state.fullTime(), color);
        // Міцність межі: тонка мідна смужка, що темніє з тріщинами.
        bar(graphics, x, 24, 3, state.strength(), state.strength() < 0.35f ? 0xC8553A : 0x86BEA8);

        float age = ClientExpanse.age(partialTick);
        ExpanseView.Hint hint = ClientExpanse.view().hint(age, state.own());
        if (hint != null) {
            float pulse = 0.7f + 0.3f * Mth.sin(age * 0.5f);
            graphics.drawCenteredString(font, hint.text(), graphics.guiWidth() / 2, 31, Shapes.alpha(hint.color(), pulse));
        }
        float toStrike = ExpanseTypes.of(state.attunement()).ticksToStrike((int) age) - Mth.frac(age);
        if (!state.own() && toStrike <= RING_TICKS) {
            renderCounterRing(graphics, toStrike);
        }
    }

    /** Кільце біля прицілу звужується до краю вікна контрхвилі. */
    private static void renderCounterRing(GuiGraphics graphics, float toStrike) {
        float cx = graphics.guiWidth() / 2f;
        float cy = graphics.guiHeight() / 2f;
        boolean open = toStrike <= SmallCircle.COUNTER_WINDOW;
        float radius = 11 + 0.6f * Math.max(0, toStrike - SmallCircle.COUNTER_WINDOW);
        Shapes.ring(graphics, cx, cy, 10, 11, Shapes.alpha(0xBFD8CC, 0.35f));
        Shapes.ring(graphics, cx, cy, radius, radius + 1.5f, Shapes.alpha(open ? AMBER : 0x6FD0D8, open ? 1 : 0.6f));
    }

    private static void renderClash(GuiGraphics graphics, Font font, ExpanseStatePayload state, int x, float partialTick) {
        float balance = ClientExpanse.balance(partialTick);
        int own = state.attunement().color();
        int rival = state.rivalAttunement().color();
        graphics.drawCenteredString(font, Component.translatable("expanse.bellwardens.clash"), graphics.guiWidth() / 2, 5, 0xF0C98A);
        graphics.fill(x - 1, 16, x + WIDTH + 1, 25, 0xD0101A1C);
        // Нерівний край: два простори проїдають один одного рядок за рядком.
        long time = System.currentTimeMillis() / 90;
        for (int row = 0; row < 7; row++) {
            float jag = ((Mth.murmurHash3Mixer((int) (time + row * 977)) & 15) - 7.5f) * 0.6f;
            int edge = x + Mth.clamp(Math.round(balance * WIDTH + jag), 0, WIDTH);
            graphics.fill(x, 17 + row, edge, 18 + row, 0xFF000000 | own);
            graphics.fill(edge, 17 + row, x + WIDTH, 18 + row, 0xFF000000 | rival);
            graphics.fill(Math.max(x, edge - 1), 17 + row, Math.min(x + WIDTH, edge + 1), 18 + row, 0xFFFFF1D0);
        }
        graphics.fill(x + WIDTH / 2, 15, x + WIDTH / 2 + 1, 26, 0xFFF0B04E);
        graphics.drawString(font, state.owner(), x, 29, 0x9FE0DC);
        graphics.drawString(font, state.rival(), x + WIDTH - font.width(state.rival()), 29, 0xF0A878);
        if (state.own() || state.rivalSelf()) {
            graphics.drawCenteredString(font, Component.translatable("expanse.bellwardens.clash_hint"), graphics.guiWidth() / 2, 41, 0xBFD8CC);
        }
    }

    private static void bar(GuiGraphics graphics, int x, int y, int height, float value, int color) {
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + height + 1, 0xB0101A1C);
        graphics.fill(x, y, x + Math.round(WIDTH * Mth.clamp(value, 0, 1)), y + height, 0xFF000000 | color);
    }
}
