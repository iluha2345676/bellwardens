package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Спільні форми для скла, глини й світла: куля, тіло обертання, диск і відрізок без текстури. */
public final class Meshes {
    public static final ResourceLocation GLASS = Bellwardens.id("textures/entity/glass.png");
    public static final ResourceLocation CLAY = Bellwardens.id("textures/entity/clay.png");
    public static final ResourceLocation FIRED_CLAY = Bellwardens.id("textures/entity/fired_clay.png");
    public static final ResourceLocation WHEEL = Bellwardens.id("textures/entity/potters_wheel.png");
    public static final ResourceLocation IRON = Bellwardens.id("textures/entity/iron.png");
    public static final ResourceLocation RUSTED = Bellwardens.id("textures/entity/rusted.png");
    public static final ResourceLocation ICE = Bellwardens.id("textures/entity/ice.png");
    static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("textures/block/snow.png");
    static final ResourceLocation WOOD = ResourceLocation.withDefaultNamespace("textures/block/stripped_oak_log.png");
    /** Світло, що додається до картинки й не має текстури. */
    static final RenderType LIGHT = RenderType.lightning();
    private static final int SEGMENTS = 16;
    private static final int ROWS = 10;

    private Meshes() {}

    /** Освітлена вершина непрозорої речі. */
    public static void lit(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                    float nx, float ny, float nz, int color, int light) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, nx, ny, nz);
    }

    /** Коробка: кожна грань має всю текстуру. */
    public static void box(VertexConsumer buffer, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2,
                    int color, int light) {
        boxFace(buffer, pose, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, 0, 0, 1, color, light);
        boxFace(buffer, pose, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, 0, 0, -1, color, light);
        boxFace(buffer, pose, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, 1, 0, 0, color, light);
        boxFace(buffer, pose, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, -1, 0, 0, color, light);
        boxFace(buffer, pose, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, 0, 1, 0, color, light);
        boxFace(buffer, pose, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0, -1, 0, color, light);
    }

    private static void boxFace(VertexConsumer buffer, PoseStack.Pose pose, float ax, float ay, float az, float bx, float by, float bz,
                                float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz,
                                int color, int light) {
        lit(buffer, pose, ax, ay, az, 0, 1, nx, ny, nz, color, light);
        lit(buffer, pose, bx, by, bz, 1, 1, nx, ny, nz, color, light);
        lit(buffer, pose, cx, cy, cz, 1, 0, nx, ny, nz, color, light);
        lit(buffer, pose, dx, dy, dz, 0, 0, nx, ny, nz, color, light);
    }

    /** Кристал: чотиригранне вістря від основи до кінця. Від'ємна довжина спрямовує його вниз. */
    public static void spike(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float half, float length,
                             float leanX, float leanZ, int color, int light) {
        for (int i = 0; i < 4; i++) {
            float a = Mth.HALF_PI * i + Mth.HALF_PI / 2;
            float b = a + Mth.HALF_PI;
            float nx = Mth.cos(a + Mth.HALF_PI / 2);
            float nz = Mth.sin(a + Mth.HALF_PI / 2);
            float tipX = x + leanX;
            float tipZ = z + leanZ;
            lit(buffer, pose, x + Mth.cos(a) * half, y, z + Mth.sin(a) * half, 0, 1, nx, 0.3f, nz, color, light);
            lit(buffer, pose, x + Mth.cos(b) * half, y, z + Mth.sin(b) * half, 1, 1, nx, 0.3f, nz, color, light);
            lit(buffer, pose, tipX, y + length, tipZ, 0.5f, 0, nx, 0.3f, nz, color, light);
            lit(buffer, pose, tipX, y + length, tipZ, 0.5f, 0, nx, 0.3f, nz, color, light);
        }
    }

    /** Тіло обертання навколо осі Y: радіуси шарів знизу вгору. Нормалі дивляться вбік, цього досить для світлотіні. */
    static void lathe(VertexConsumer buffer, PoseStack.Pose pose, float[] radii, float height, int light) {
        for (int row = 0; row + 1 < radii.length; row++) {
            float y1 = height * row / (radii.length - 1);
            float y2 = height * (row + 1) / (radii.length - 1);
            for (int i = 0; i < SEGMENTS; i++) {
                float a = Mth.TWO_PI * i / SEGMENTS;
                float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
                float middle = (a + b) / 2;
                float nx = Mth.cos(middle);
                float nz = Mth.sin(middle);
                float u1 = i * 2f / SEGMENTS;
                float u2 = (i + 1) * 2f / SEGMENTS;
                float v1 = 1 - (float) row / (radii.length - 1);
                float v2 = 1 - (float) (row + 1) / (radii.length - 1);
                lit(buffer, pose, Mth.cos(a) * radii[row], y1, Mth.sin(a) * radii[row], u1, v1, nx, 0.2f, nz, -1, light);
                lit(buffer, pose, Mth.cos(b) * radii[row], y1, Mth.sin(b) * radii[row], u2, v1, nx, 0.2f, nz, -1, light);
                lit(buffer, pose, Mth.cos(b) * radii[row + 1], y2, Mth.sin(b) * radii[row + 1], u2, v2, nx, 0.2f, nz, -1, light);
                lit(buffer, pose, Mth.cos(a) * radii[row + 1], y2, Mth.sin(a) * radii[row + 1], u1, v2, nx, 0.2f, nz, -1, light);
            }
        }
    }

    /** Куля, що світиться сама. Верх яскравіший за низ. */
    static void glowSphere(VertexConsumer buffer, PoseStack.Pose pose, float radius, int low, int high, float alpha, float time) {
        for (int row = 0; row < ROWS; row++) {
            for (int i = 0; i < SEGMENTS; i++) {
                spherePoint(buffer, pose, radius, row, i, low, high, alpha, time);
                spherePoint(buffer, pose, radius, row, i + 1, low, high, alpha, time);
                spherePoint(buffer, pose, radius, row + 1, i + 1, low, high, alpha, time);
                spherePoint(buffer, pose, radius, row + 1, i, low, high, alpha, time);
            }
        }
    }

    private static void spherePoint(VertexConsumer buffer, PoseStack.Pose pose, float radius, int row, int segment,
                                    int low, int high, float alpha, float time) {
        float up = (float) row / ROWS;
        float lift = up * Mth.PI - Mth.HALF_PI;
        float angle = Mth.TWO_PI * (segment % SEGMENTS) / SEGMENTS;
        float wobble = radius * (1 + 0.025f * Mth.sin(time * 0.25f + up * 5 + angle * 2));
        float flat = Mth.cos(lift) * wobble;
        WaterMesh.vertex(buffer, pose, Mth.cos(angle) * flat, Mth.sin(lift) * wobble, Mth.sin(angle) * flat,
                (float) segment / SEGMENTS * 2 + time * 0.004f, up, WaterMesh.mix(low, high, up), alpha);
    }

    /** Диск із малюнком, повернутий на кут angle. */
    public static void disc(VertexConsumer buffer, PoseStack.Pose pose, float radius, float y, float angle, int color, float alpha,
                            int light) {
        int rgba = (color & 0xFFFFFF) | Mth.clamp((int) (alpha * 255), 0, 255) << 24;
        int segments = SEGMENTS * 2;
        for (int i = 0; i < segments; i++) {
            float a = Mth.TWO_PI * i / segments;
            float b = Mth.TWO_PI * (i + 1) / segments;
            lit(buffer, pose, 0, y, 0, 0.5f, 0.5f, 0, 1, 0, rgba, light);
            lit(buffer, pose, 0, y, 0, 0.5f, 0.5f, 0, 1, 0, rgba, light);
            discPoint(buffer, pose, radius, y, a, angle, rgba, light);
            discPoint(buffer, pose, radius, y, b, angle, rgba, light);
        }
    }

    private static void discPoint(VertexConsumer buffer, PoseStack.Pose pose, float radius, float y, float a, float turn, int rgba, int light) {
        lit(buffer, pose, Mth.cos(a + turn) * radius, y, Mth.sin(a + turn) * radius,
                0.5f + 0.5f * Mth.cos(a), 0.5f + 0.5f * Mth.sin(a), 0, 1, 0, rgba, light);
    }

    /** Вершина чистого світла. */
    public static void glow(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int rgb, float alpha) {
        buffer.addVertex(pose, x, y, z).setColor((rgb & 0xFFFFFF) | Mth.clamp((int) (alpha * 255), 0, 255) << 24);
    }
}
