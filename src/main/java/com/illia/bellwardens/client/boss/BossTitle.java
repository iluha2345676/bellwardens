package com.illia.bellwardens.client.boss;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ScreenEffects;
import com.illia.bellwardens.entity.boss.PromiseKind;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Великий напис на початку бою, під час відкриття обширу й Ночі без дзвонів: назва розходиться від середини, а під нею проступає обіцянка. */
public final class BossTitle {
    private static final float SECONDS = 5;
    private static Component heading;
    private static Component line;
    private static int color;
    private static long start;

    private BossTitle() {}

    static void showName(PromiseKind kind) {
        show(kind.displayName(), kind.promise(), kind.color());
    }

    public static void showExpanse(PromiseKind kind) {
        show(kind.expanseName(), Component.translatable("boss.bellwardens.expanse_of", kind.displayName()), kind.color());
    }

    /** Будь-який великий напис: ним же оголошують Ніч без дзвонів. */
    public static void show(Component newHeading, Component newLine, int newColor) {
        heading = newHeading;
        line = newLine;
        color = newColor;
        start = Util.getMillis();
        ScreenEffects.ring(0.7f, newColor);
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (heading == null || Minecraft.getInstance().options.hideGui) {
            return;
        }
        float time = (Util.getMillis() - start) / 1000f;
        if (time > SECONDS) {
            heading = null;
            return;
        }
        Font font = Minecraft.getInstance().font;
        String name = heading.getString();
        float middle = graphics.guiWidth() / 2f;
        float baseline = graphics.guiHeight() * 0.36f;
        float fade = Mth.clamp(Math.min(time * 2, (SECONDS - time) * 1.6f), 0, 1);
        float spread = 1 - (float) Math.pow(1 - Mth.clamp(time / 1.4f, 0, 1), 3);
        float spacing = 1 + 2.2f * spread;
        float full = font.width(name) + spacing * (name.length() - 1);
        float scale = Math.min(2.6f, (graphics.guiWidth() - 60) / (font.width(name) + 3.2f * name.length()));

        int band = Math.round(baseline);
        graphics.fillGradient(0, band - 34, graphics.guiWidth(), band, Shapes.alpha(0x0B0F12, 0), Shapes.alpha(0x0B0F12, 0.7f * fade));
        graphics.fillGradient(0, band, graphics.guiWidth(), band + 38, Shapes.alpha(0x0B0F12, 0.7f * fade), Shapes.alpha(0x0B0F12, 0));

        float x = middle - full * scale / 2;
        for (int i = 0; i < name.length() && fade > 0.05f; i++) {
            String letter = name.substring(i, i + 1);
            // Дальші від середини літери проступають пізніше.
            float away = Math.abs(i - (name.length() - 1) / 2f) / name.length();
            float shown = Mth.clamp((time - away * 1.2f) * 2.5f, 0, 1) * fade;
            if (shown > 0.05f) {
                graphics.pose().pushPose();
                graphics.pose().translate(x, baseline, 0);
                graphics.pose().scale(scale, scale, 1);
                graphics.drawString(font, letter, 0, -4, Shapes.alpha(0xFFF1D8, shown), true);
                graphics.pose().popPose();
            }
            x += (font.width(letter) + spacing) * scale;
        }
        float half = (full * scale / 2 + 14) * spread;
        Shapes.line(graphics, middle - half, baseline + 7 * scale, middle + half, baseline + 7 * scale, 1, Shapes.alpha(color, 0.9f * fade));
        for (int side = -1; side <= 1; side += 2) {
            Shapes.notchGlyph(graphics, Math.round(middle + side * (half + 9)) - 4, Math.round(baseline + 7 * scale) - 5, name.hashCode() + side, Shapes.alpha(color, fade));
        }
        float said = Mth.clamp((time - 0.9f) * 1.5f, 0, 1) * fade;
        if (said > 0.05f) {
            graphics.drawCenteredString(font, line, Math.round(middle), Math.round(baseline + 7 * scale + 9), Shapes.alpha(0xD8CDB4, said));
        }
    }
}
