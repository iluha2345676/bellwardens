package com.illia.bellwardens.client.boss;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.expanse.ClientArena;
import com.illia.bellwardens.client.expanse.ClientExpanse;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.entity.boss.ClassroomEntity;
import com.illia.bellwardens.entity.boss.FairEntity;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.SilentEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Смуга здоров'я боса: карбована мідна рамка, поділена на три розділи, а під нею підказка про правило обширу. */
public final class BossHud {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/gui/boss_bar.png");
    private static final int WIDTH = 216;
    private static final int HEIGHT = 20;
    private static final int FILL = 196;
    private static final int FILL_HEIGHT = 6;
    private static final int SHEET = 256;
    private static final int SHEET_HEIGHT = 64;
    /** Стільки місця вгорі займає смуга обширу гравця. */
    private static final int EXPANSE_SHIFT = 38;

    private BossHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        GreatPromise boss = ClientBoss.nearest();
        if (boss == null || minecraft.options.hideGui) {
            return;
        }
        float time = boss.tickCount + delta.getGameTimeDeltaPartialTick(false);
        int x = (graphics.guiWidth() - WIDTH) / 2;
        int y = ClientExpanse.state() == null ? 4 : 4 + EXPANSE_SHIFT;
        int color = boss.kind().color();
        Font font = minecraft.font;
        graphics.drawCenteredString(font, boss.kind().displayName(), graphics.guiWidth() / 2, y, 0xFFE9CF9A);

        int left = x + (WIDTH - FILL) / 2;
        int top = y + 11 + 7;
        graphics.fill(left, top, left + FILL, top + FILL_HEIGHT, 0xD0101A1C);
        fill(graphics, left, top, ClientBoss.trail(), 0xFFF1D0, 0.75f);
        // Поки бос під захистом, смуга блякне.
        boolean sealed = boss.isGathering() || boss instanceof SilentEntity silent && silent.isLocked() || boss instanceof FairEntity fair && fair.isHiding();
        fill(graphics, left, top, boss.getHealth() / boss.getMaxHealth(), color, sealed ? 0.45f : 1);
        if (boss.isStunned()) {
            graphics.fill(left, top, left + FILL, top + FILL_HEIGHT, Shapes.alpha(0xFFFFFF, 0.25f + 0.2f * Mth.sin(time * 0.6f)));
        }
        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, x, y + 11, 0, 0, WIDTH, HEIGHT, SHEET, SHEET_HEIGHT);
        for (int mark = 1; mark < 3; mark++) {
            // Насічки між розділами: пройдена гасне.
            int at = left + FILL * mark / 3;
            boolean open = boss.chapter() <= 3 - mark;
            graphics.fill(at - 1, top - 2, at + 1, top + FILL_HEIGHT + 2, open ? 0xFFE9B45C : 0xFF4A3A2A);
        }
        hint(graphics, font, boss, y + HEIGHT + 14, time);
    }

    private static void fill(GuiGraphics graphics, int x, int y, float share, int color, float alpha) {
        int width = Math.round(FILL * Mth.clamp(share, 0, 1));
        RenderSystem.enableBlend();
        graphics.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha);
        graphics.blit(TEXTURE, x, y, 0, 32, width, FILL_HEIGHT, SHEET, SHEET_HEIGHT);
        graphics.setColor(1, 1, 1, 1);
    }

    private static void hint(GuiGraphics graphics, Font font, GreatPromise boss, int y, float time) {
        int middle = graphics.guiWidth() / 2;
        int pause = ClientArena.pauseSeconds();
        Component text = pause > 0 ? Component.translatable("boss.bellwardens.paused", pause) : boss.hint();
        if (text == null || boss.isDeadOrDying()) {
            return;
        }
        int half = font.width(text) / 2 + 6;
        graphics.fillGradient(middle - half, y - 3, middle + half, y + 11, 0xB0101A1C, 0x60101A1C);
        graphics.drawCenteredString(font, text, middle, y, Shapes.alpha(pause > 0 || boss.isStunned() ? 0x9FE0DC : 0xFFD08A, 0.8f + 0.2f * Mth.sin(time * 0.35f)));
        if (boss instanceof ClassroomEntity classroom && classroom.isAsking()) {
            // Крейдяна риска коротшає, поки лунає завдання.
            int length = Math.round(half * Mth.clamp(classroom.gauge(), 0, 1));
            graphics.fill(middle - length, y + 11, middle + length, y + 12, 0xFFF0F0E8);
        }
    }
}
