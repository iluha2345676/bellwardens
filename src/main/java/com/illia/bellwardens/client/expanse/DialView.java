package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clock.DialRhythm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** «Тринадцята година»: дві велетенські стрілки над циферблатом і світлі клини там, куди вони зараз підуть. */
final class DialView implements ExpanseView {
    static final DialView INSTANCE = new DialView();
    private static final RenderType LIGHT = RenderType.lightning();
    private static final RenderType METAL = RenderType.entityCutoutNoCull(Bellwardens.id("textures/entity/brass.png"));
    private static final float EDGE = ExpanseDimension.RADIUS - 1;
    private static final float HOUR = Mth.TWO_PI / 12;
    private static final int LONG_COLOR = 0xFFB040;
    private static final int SHORT_COLOR = 0xFF6A3C;

    private DialView() {}

    @Override
    public int kind() {
        return 5;
    }

    @Override
    public float mood(float age) {
        return DialRhythm.warning(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.15f, 0.22f), Mth.lerp(mood, 0.105f, 0.13f), Mth.lerp(mood, 0.06f, 0.05f), 24, 68);
    }

    @Override
    public Hint hint(float age, boolean own) {
        return age % DialRhythm.PERIOD < DialRhythm.WARN ? null : Hint.of(own ? "dial_own" : "dial_warn", 0xFFD890);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.DIAL_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (random.nextInt(9) == 0) {
            level.addParticle(ModParticles.COG.get(), spot.x, spot.y + 5, spot.z, 0, 0, 0);
        }
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y + 1.03 - camera.y, center.z - camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        int next = (int) age / DialRhythm.PERIOD;
        float phase = age % DialRhythm.PERIOD;
        float longHour = DialRhythm.hour(next);
        float shortHour = longHour;
        if (next > 0 && phase < DialRhythm.SWEEP) {
            float swept = DialRhythm.swept(phase);
            longHour = DialRhythm.hour(next - 1) + DialRhythm.path(next - 1, false) * swept;
            shortHour = DialRhythm.hour(next - 1) - DialRhythm.path(next - 1, true) * swept;
        }
        VertexConsumer metal = buffers.getBuffer(METAL);
        hand(metal, poseStack, longHour, (float) DialRhythm.INNER + 0.3f, EDGE - 0.5f, 0.75f);
        hand(metal, poseStack, shortHour, 1.2f, (float) DialRhythm.INNER - 0.4f, 0.95f);
        buffers.endBatch(METAL);
        VertexConsumer light = buffers.getBuffer(LIGHT);
        float warning = DialRhythm.warning(age);
        if (warning > 0) {
            float strong = Math.min(1, warning * 3) * (0.8f + 0.2f * Mth.sin(age * 0.6f));
            int hour = DialRhythm.hour(next);
            wedge(light, poseStack.last(), hour, DialRhythm.path(next, false), (float) DialRhythm.INNER + 0.5f, EDGE, LONG_COLOR, strong, warning);
            wedge(light, poseStack.last(), hour, -DialRhythm.path(next, true), 0, (float) DialRhythm.INNER - 0.5f, SHORT_COLOR, strong, warning);
        }
        if (next > 0 && phase < DialRhythm.SWEEP) {
            // За стрілками лишається світлий слід.
            trail(light, poseStack.last(), longHour, -1.6f, (float) DialRhythm.INNER, EDGE, LONG_COLOR);
            trail(light, poseStack.last(), shortHour, 1.6f, 0, (float) DialRhythm.INNER, SHORT_COLOR);
        }
        buffers.endBatch(LIGHT);
        poseStack.popPose();
    }

    /** Стрілка: латунна балка, що звужується до вістря. */
    private static void hand(VertexConsumer buffer, PoseStack poseStack, float hour, float from, float to, float width) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(-hour * HOUR));
        PoseStack.Pose pose = poseStack.last();
        float length = to - from;
        for (int part = 0; part < 6; part++) {
            float near = from + length * part / 6;
            float far = from + length * (part + 1) / 6;
            float half = width * (part == 4 ? 1.25f : part == 5 ? 0.45f : 0.55f);
            Meshes.box(buffer, pose, -half, 0.55f, -far, half, 0.95f, -near, -1, LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, float hour, float radius, int color, float alpha) {
        Meshes.glow(buffer, pose, Mth.sin(hour * HOUR) * radius, 0, -Mth.cos(hour * HOUR) * radius, color, alpha);
    }

    /** Клин, який пройде стрілка. Світла смуга біжить ним у бік руху, тому напрям видно заздалегідь. */
    private static void wedge(VertexConsumer buffer, PoseStack.Pose pose, float hour, float path, float inner, float outer,
                              int color, float strong, float warning) {
        int steps = Math.round(Math.abs(path) * 6);
        float run = warning * 3 % 1;
        for (int i = 0; i < steps; i++) {
            float at = (float) i / steps;
            float glint = Math.max(0, 1 - Math.abs(at - run) * 7);
            float alpha = (0.30f + 0.35f * glint) * strong;
            float a = hour + path * at;
            float b = hour + path * (i + 1) / steps;
            point(buffer, pose, a, inner, color, alpha * 0.7f);
            point(buffer, pose, a, outer, color, alpha);
            point(buffer, pose, b, outer, color, alpha);
            point(buffer, pose, b, inner, color, alpha * 0.7f);
        }
    }

    private static void trail(VertexConsumer buffer, PoseStack.Pose pose, float hour, float back, float inner, float outer, int color) {
        for (int i = 0; i < 8; i++) {
            float a = hour + back * i / 8;
            float b = hour + back * (i + 1) / 8;
            float near = 0.8f * (1 - i / 8f);
            float far = 0.8f * (1 - (i + 1) / 8f);
            point(buffer, pose, a, inner, color, near);
            point(buffer, pose, a, outer, color, near);
            point(buffer, pose, b, outer, color, far);
            point(buffer, pose, b, inner, color, far);
        }
    }
}
