package com.illia.bellwardens.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Прості фігури для інтерфейсу: лінія, кільце, знак із насічок. Кольори у форматі ARGB. */
public final class Shapes {
    private static final int SEGMENTS = 64;

    private Shapes() {}

    /** Замінює прозорість кольору. Alpha від 0 до 1. */
    public static int alpha(int color, float alpha) {
        return (color & 0xFFFFFF) | (Mth.clamp((int) (alpha * 255), 0, 255) << 24);
    }

    public static void line(GuiGraphics graphics, float x1, float y1, float x2, float y2, float width, int color) {
        float length = Mth.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1));
        if (length < 0.01f) {
            return;
        }
        float nx = -(y2 - y1) / length * width / 2;
        float ny = (x2 - x1) / length * width / 2;
        BufferBuilder buffer = begin(graphics, VertexFormat.Mode.TRIANGLE_STRIP);
        Matrix4f pose = graphics.pose().last().pose();
        buffer.addVertex(pose, x1 + nx, y1 + ny, 0).setColor(color);
        buffer.addVertex(pose, x1 - nx, y1 - ny, 0).setColor(color);
        buffer.addVertex(pose, x2 + nx, y2 + ny, 0).setColor(color);
        buffer.addVertex(pose, x2 - nx, y2 - ny, 0).setColor(color);
        end(buffer);
    }

    /** Кільце. Якщо внутрішній радіус нульовий, виходить круг. */
    public static void ring(GuiGraphics graphics, float cx, float cy, float inner, float outer, int color) {
        BufferBuilder buffer = begin(graphics, VertexFormat.Mode.TRIANGLE_STRIP);
        Matrix4f pose = graphics.pose().last().pose();
        for (int i = 0; i <= SEGMENTS; i++) {
            float angle = Mth.TWO_PI * i / SEGMENTS;
            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);
            buffer.addVertex(pose, cx + cos * outer, cy + sin * outer, 0).setColor(color);
            buffer.addVertex(pose, cx + cos * inner, cy + sin * inner, 0).setColor(color);
        }
        end(buffer);
    }

    /** Знак дзвонаря 9x11: вертикальна риска, бічні насічки й крапка. Вигляд залежить від числа seed. */
    public static void notchGlyph(GuiGraphics graphics, int x, int y, int seed, int color) {
        int bits = Mth.murmurHash3Mixer(seed * 31 + 7);
        graphics.fill(x + 4, y, x + 5, y + 11, color);
        for (int row = 0; row < 5; row++) {
            int kind = bits >>> (row * 3) & 7;
            int rowY = y + 1 + row * 2;
            if ((kind & 1) != 0) {
                graphics.fill(x + 4 - 1 - (kind >> 1 & 1) * 2, rowY, x + 4, rowY + 1, color);
            }
            if ((kind & 4) != 0) {
                graphics.fill(x + 5, rowY, x + 7 + (kind >> 1 & 1) * 2, rowY + 1, color);
            }
        }
        int dot = (bits >>> 16 & 1) * 7;
        graphics.fill(x + dot, y + 9, x + dot + 2, y + 11, color);
    }

    private static BufferBuilder begin(GuiGraphics graphics, VertexFormat.Mode mode) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(mode, DefaultVertexFormat.POSITION_COLOR);
    }

    private static void end(BufferBuilder buffer) {
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
    }
}
