package com.illia.bellwardens.client.aura;

import com.illia.bellwardens.client.ClientAuras;
import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.client.render.WaterMesh;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.data.Rank;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Аура дзвонаря. Це не полум'я, а звук, який стало видно: чим вищий ранг, тим більше його шарів.
 * Учень має одне кільце біля ніг, Вістовий два, що підіймаються до плечей. У Дзвонаря навколо пояса ходять берестяні насічки,
 * у Старшого над плечима гойдаються шість дзвіночків, а над Голосом проступає обрис великого дзвона.
 */
public final class AuraView {
    private static final int AMBER = 0xF0B04E;
    private static final int PATINA = 0x6FD0B0;
    private static final int COPPER = 0xD98A4E;
    private static final double SIGHT = 48 * 48;
    /** Обрис великого дзвона: висота кільця й радіус, знизу вгору. */
    private static final float[][] GREAT_BELL = {{0.05f, 1.55f}, {0.25f, 1.36f}, {0.6f, 1.16f}, {1.05f, 1.03f}, {1.5f, 0.95f}, {1.95f, 0.82f}, {2.25f, 0.55f}, {2.38f, 0.2f}};
    private static final float[][] SMALL_BELL = {{0, 0.085f}, {0.035f, 0.066f}, {0.09f, 0.055f}, {0.13f, 0.03f}, {0.15f, 0.008f}};

    private AuraView() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ClientAuras.active().isEmpty() || !ClientConfig.AURAS.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer light = buffers.getBuffer(RenderType.lightning());
        PoseStack poseStack = event.getPoseStack();
        for (ClientAuras.Aura aura : ClientAuras.active().values()) {
            Entity entity = minecraft.level.getEntity(aura.state().entityId());
            if (entity == null || entity.isInvisible() || aura.state().voiceless() || entity.distanceToSqr(camera) > SIGHT) {
                continue;
            }
            boolean ownView = entity == minecraft.getCameraEntity() && !event.getCamera().isDetached();
            Vec3 at = entity.getPosition(partialTick);
            poseStack.pushPose();
            poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            float time = (entity.tickCount + partialTick) / 20f;
            float shown = ease(aura.shown(partialTick));
            if (shown > 0.01f) {
                body(light, poseStack, aura, time, shown, ownView);
            }
            float calm = ease(aura.calm(partialTick));
            if (calm > 0.01f) {
                bowl(light, poseStack.last(), time, calm);
            }
            poseStack.popPose();
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    private static void body(VertexConsumer light, PoseStack poseStack, ClientAuras.Aura aura, float time, float shown, boolean ownView) {
        Rank rank = Rank.forLevel(aura.state().level());
        // У межах рангу аура теж росте: ширшає і яснішає з кожним рівнем.
        float growth = rank.progress(aura.state().level());
        float bright = shown * (0.5f + 0.25f * growth);
        int tone = aura.state().attunement().map(attunement -> WaterMesh.mix(attunement.color(), AMBER, 0.45f)).orElse(AMBER);
        PoseStack.Pose pose = poseStack.last();
        int order = rank.ordinal();

        // Кільця звуку: з'являються біля ніг, підіймаються й тануть.
        int rings = 1 + Math.min(order, 3);
        float top = ownView ? 0.35f : order == 0 ? 0.8f : 1.7f;
        for (int i = 0; i < rings; i++) {
            float way = Mth.frac(time * 0.45f + (float) i / rings);
            float fade = Mth.sin(way * Mth.PI);
            string(light, pose, way * top, 0.62f + 0.12f * growth + 0.1f * Mth.sin(way * 5), 0.022f, 0.02f * (1 - way), time + i * 2, i % 2 == 0 ? tone : COPPER, bright * fade);
        }
        if (order >= Rank.RINGER.ordinal() && !ownView) {
            notches(light, pose, 0.95f, 0.74f + 0.08f * growth, time, tone, bright);
        }
        if (order >= Rank.ELDER.ordinal() && !ownView && ClientConfig.QUALITY.get() != ClientConfig.Quality.LOW) {
            smallBells(light, poseStack, time, bright);
        }
        if (order >= Rank.VOICE.ordinal() && !ownView) {
            greatBell(light, pose, time, shown * (0.2f + 0.1f * growth), tone);
        }
    }

    /** Кільце, що дрижить, як струна. */
    private static void string(VertexConsumer light, PoseStack.Pose pose, float y, float radius, float half, float tremble, float time, int color, float alpha) {
        int segments = ClientConfig.QUALITY.get().segments;
        for (int i = 0; i < segments; i++) {
            float a = Mth.TWO_PI * i / segments;
            float b = Mth.TWO_PI * (i + 1) / segments;
            float ya = y + tremble * Mth.sin(a * 6 + time * 21);
            float yb = y + tremble * Mth.sin(b * 6 + time * 21);
            band(light, pose, Mth.cos(a) * radius, ya, Mth.sin(a) * radius, Mth.cos(b) * radius, yb, Mth.sin(b) * radius, half, color, alpha);
        }
    }

    /** Відрізок стрічки: ясний посередині й прозорий по краях. Видно з обох боків. */
    private static void band(VertexConsumer light, PoseStack.Pose pose, float ax, float ay, float az, float bx, float by, float bz, float half, int color, float alpha) {
        for (int edge = -1; edge <= 1; edge += 2) {
            float reach = half * 2.4f * edge;
            quad(light, pose, ax, ay, az, bx, by, bz, bx, by + reach, bz, ax, ay + reach, az, color, alpha, 0);
        }
    }

    private static void quad(VertexConsumer light, PoseStack.Pose pose, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, int color, float near, float far) {
        Meshes.glow(light, pose, ax, ay, az, color, near);
        Meshes.glow(light, pose, bx, by, bz, color, near);
        Meshes.glow(light, pose, cx, cy, cz, color, far);
        Meshes.glow(light, pose, dx, dy, dz, color, far);
        Meshes.glow(light, pose, dx, dy, dz, color, far);
        Meshes.glow(light, pose, cx, cy, cz, color, far);
        Meshes.glow(light, pose, bx, by, bz, color, near);
        Meshes.glow(light, pose, ax, ay, az, color, near);
    }

    /** Насічки, якими дзвонарі пишуть на бересті, ходять колом і по черзі яснішають. */
    private static void notches(VertexConsumer light, PoseStack.Pose pose, float y, float radius, float time, int color, float alpha) {
        int count = 10;
        for (int i = 0; i < count; i++) {
            float angle = Mth.TWO_PI * i / count + time * 0.35f;
            float glow = alpha * (0.45f + 0.55f * Math.max(0, Mth.sin(time * 2.2f - i * Mth.TWO_PI / count)));
            float height = y + 0.03f * Mth.sin(time * 1.7f + i);
            stroke(light, pose, angle, radius, 0, height - 0.11f, 0, height + 0.11f, color, glow);
            int seed = i * 7 + 3;
            for (int k = 0; k < 2 + seed % 2; k++) {
                float at = height - 0.07f + 0.07f * k;
                float side = (seed >> k & 1) == 0 ? 0.07f : -0.07f;
                stroke(light, pose, angle, radius, 0, at, side, at + 0.03f, color, glow);
            }
        }
    }

    /** Риска на поверхні уявного циліндра: s іде вздовж кола, h угору. */
    private static void stroke(VertexConsumer light, PoseStack.Pose pose, float angle, float radius, float s1, float h1, float s2, float h2, int color, float alpha) {
        float length = (float) Math.hypot(s2 - s1, h2 - h1);
        float ps = (h2 - h1) / length * 0.011f;
        float ph = -(s2 - s1) / length * 0.011f;
        float a1 = angle + (s1 + ps) / radius;
        float a2 = angle + (s2 + ps) / radius;
        float a3 = angle + (s2 - ps) / radius;
        float a4 = angle + (s1 - ps) / radius;
        quad(light, pose, Mth.cos(a1) * radius, h1 + ph, Mth.sin(a1) * radius, Mth.cos(a2) * radius, h2 + ph, Mth.sin(a2) * radius,
                Mth.cos(a3) * radius, h2 - ph, Mth.sin(a3) * radius, Mth.cos(a4) * radius, h1 - ph, Mth.sin(a4) * radius, color, alpha, alpha);
    }

    /** Шість дзвіночків висять на спільному кільці й гойдаються один за одним. */
    private static void smallBells(VertexConsumer light, PoseStack poseStack, float time, float alpha) {
        string(light, poseStack.last(), 2.02f, 0.78f, 0.01f, 0, time, COPPER, alpha * 0.8f);
        for (int i = 0; i < 6; i++) {
            float angle = Mth.TWO_PI * i / 6 - time * 0.25f;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(angle) * 0.78f, 2.02f, Mth.sin(angle) * 0.78f);
            poseStack.mulPose(Axis.YP.rotation(-angle));
            poseStack.mulPose(Axis.XP.rotation(0.38f * Mth.sin(time * 3.4f - i)));
            poseStack.translate(0, -0.2f, 0);
            contour(light, poseStack.last(), SMALL_BELL, 8, AMBER, alpha * 0.9f, alpha * 0.5f);
            poseStack.popPose();
        }
    }

    /** Обрис дзвона навколо того, чий голос уже чують усі: самі лише кільця, крізь які все видно. */
    private static void greatBell(VertexConsumer light, PoseStack.Pose pose, float time, float alpha, int color) {
        float swell = 1 + 0.025f * Mth.sin(time * 2.6f);
        for (int i = 0; i < GREAT_BELL.length; i++) {
            float wave = Math.max(0, Mth.sin(time * 2.6f - i * 0.7f));
            string(light, pose, GREAT_BELL[i][0], GREAT_BELL[i][1] * swell, 0.016f, 0.008f, time + i, i % 3 == 0 ? COPPER : color, alpha * (0.7f + 1.1f * wave));
        }
    }

    /** Поверхня обертання зі світла. */
    private static void contour(VertexConsumer light, PoseStack.Pose pose, float[][] profile, int segments, int color, float low, float high) {
        for (int row = 0; row + 1 < profile.length; row++) {
            for (int i = 0; i < segments; i++) {
                float a = Mth.TWO_PI * i / segments;
                float b = Mth.TWO_PI * (i + 1) / segments;
                float r1 = profile[row][1];
                float r2 = profile[row + 1][1];
                quad(light, pose, Mth.cos(a) * r1, profile[row][0], Mth.sin(a) * r1, Mth.cos(b) * r1, profile[row][0], Mth.sin(b) * r1,
                        Mth.cos(b) * r2, profile[row + 1][0], Mth.sin(b) * r2, Mth.cos(a) * r2, profile[row + 1][0], Mth.sin(a) * r2, color, low, high);
            }
        }
    }

    /** Медитація: кільця розходяться по землі, як по воді в повній чаші. */
    private static void bowl(VertexConsumer light, PoseStack.Pose pose, float time, float calm) {
        int segments = ClientConfig.QUALITY.get().segments;
        for (int ring = 0; ring < 3; ring++) {
            float way = Mth.frac(time * 0.3f + ring / 3f);
            float radius = 0.35f + 2.1f * way;
            float alpha = calm * 0.6f * (1 - way) * Math.min(1, way * 6);
            for (int i = 0; i < segments; i++) {
                float a = Mth.TWO_PI * i / segments;
                float b = Mth.TWO_PI * (i + 1) / segments;
                for (int edge = -1; edge <= 1; edge += 2) {
                    float out = radius + 0.07f * edge;
                    quad(light, pose, Mth.cos(a) * radius, 0.04f, Mth.sin(a) * radius, Mth.cos(b) * radius, 0.04f, Mth.sin(b) * radius,
                            Mth.cos(b) * out, 0.04f, Mth.sin(b) * out, Mth.cos(a) * out, 0.04f, Mth.sin(a) * out, ring == 1 ? AMBER : PATINA, alpha, 0);
                }
            }
        }
    }
}
