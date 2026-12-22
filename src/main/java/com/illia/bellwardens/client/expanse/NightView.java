package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rime.LanternRhythm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** «Довга ніч»: п'ять ліхтарів на озері. Зайві блимають і гаснуть, біля решти на снігу лежить коло тепла, а з берега сунеться холод. */
final class NightView implements ExpanseView {
    static final NightView INSTANCE = new NightView();
    private static final RenderType LIGHT = RenderType.lightning();
    private static final RenderType METAL = RenderType.entityCutoutNoCull(Meshes.IRON);
    private static final int WARM = 0xFFB050;
    private static final int COLD = 0x86C8F0;
    private static final int SEGMENTS = 32;
    /** За стільки тіків хвиля холоду пробігає озером. */
    private static final float WAVE_TICKS = 18;

    private NightView() {}

    @Override
    public int kind() {
        return 7;
    }

    @Override
    public float mood(float age) {
        return LanternRhythm.warning(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.10f, 0.035f), Mth.lerp(mood, 0.15f, 0.055f), Mth.lerp(mood, 0.25f, 0.12f), Mth.lerp(mood, 24, 13), Mth.lerp(mood, 70, 46));
    }

    @Override
    public Hint hint(float age, boolean own) {
        return age % LanternRhythm.PERIOD < LanternRhythm.WARN ? null : Hint.of(own ? "night_own" : "night_warn", 0xFFDCA0);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.NIGHT_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        level.addParticle(random.nextInt(4) == 0 ? ModParticles.FLAKE.get() : ParticleTypes.SNOWFLAKE, spot.x, spot.y + 6, spot.z,
                random.nextGaussian() * 0.03, -0.05, random.nextGaussian() * 0.03);
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y + 1.03 - camera.y, center.z - camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        int next = (int) age / LanternRhythm.PERIOD;
        float phase = age % LanternRhythm.PERIOD;
        float warning = LanternRhythm.warning(age);
        VertexConsumer metal = buffers.getBuffer(METAL);
        for (int i = 0; i < LanternRhythm.LANTERNS; i++) {
            frame(metal, poseStack.last(), (float) LanternRhythm.x(i), (float) LanternRhythm.z(i));
        }
        buffers.endBatch(METAL);
        VertexConsumer light = buffers.getBuffer(LIGHT);
        for (int i = 0; i < LanternRhythm.LANTERNS; i++) {
            flame(light, poseStack, i, glow(next, i, phase, warning, age), LanternRhythm.isLit(next, i) ? warning : 0, age);
        }
        if (next > 0 && phase < WAVE_TICKS) {
            wave(light, poseStack.last(), phase / WAVE_TICKS);
        }
        buffers.endBatch(LIGHT);
        poseStack.popPose();
    }

    /** Яскравість ліхтаря: після хвилі всі розгоряються знову, а перед наступною зайві блимають і гаснуть. */
    private static float glow(int beat, int lantern, float phase, float warning, float age) {
        float kindled = beat == 0 || LanternRhythm.isLit(beat - 1, lantern) ? 1 : Mth.clamp((phase - WAVE_TICKS) / 16, 0, 1);
        if (warning <= 0 || LanternRhythm.isLit(beat, lantern)) {
            return kindled;
        }
        boolean blink = Mth.sin(age * 1.3f + lantern * 2) + Mth.sin(age * 2.9f) > warning * 3 - 1.2f;
        return kindled * (1 - warning) * (blink ? 1 : 0.25f);
    }

    /** Ліхтар на стовпі: дашок, дно й чотири прути. */
    private static void frame(VertexConsumer buffer, PoseStack.Pose pose, float x, float z) {
        Meshes.box(buffer, pose, x - 0.55f, 4, z - 0.55f, x + 0.55f, 4.12f, z + 0.55f, 0xFF4C5660, LightTexture.FULL_BRIGHT);
        Meshes.box(buffer, pose, x - 0.6f, 5.1f, z - 0.6f, x + 0.6f, 5.25f, z + 0.6f, 0xFF4C5660, LightTexture.FULL_BRIGHT);
        Meshes.box(buffer, pose, x - 0.3f, 5.25f, z - 0.3f, x + 0.3f, 5.5f, z + 0.3f, 0xFFE8F0F4, LightTexture.FULL_BRIGHT);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                Meshes.box(buffer, pose, x + sx * 0.48f - 0.05f, 4.1f, z + sz * 0.48f - 0.05f, x + sx * 0.48f + 0.05f, 5.1f, z + sz * 0.48f + 0.05f, 0xFF4C5660, LightTexture.FULL_BRIGHT);
            }
        }
    }

    /** Полум'я, коло тепла на снігу й, коли надходить ніч, світлова завіса на межі безпеки. */
    private static void flame(VertexConsumer buffer, PoseStack poseStack, int lantern, float glow, float safe, float age) {
        if (glow <= 0.02f) {
            return;
        }
        float x = (float) LanternRhythm.x(lantern);
        float z = (float) LanternRhythm.z(lantern);
        PoseStack.Pose pose = poseStack.last();
        float flicker = 0.9f + 0.1f * Mth.sin(age * 0.7f + lantern * 2);
        for (int turn = 0; turn < 3; turn++) {
            float a = Mth.PI * turn / 3;
            float dx = Mth.cos(a) * 0.4f;
            float dz = Mth.sin(a) * 0.4f;
            // Обидва боки, бо світло малюється лише з лиця.
            for (int face = -1; face <= 1; face += 2) {
                float ex = dx * face;
                float ez = dz * face;
                Meshes.glow(buffer, pose, x - ex, 4.15f, z - ez, WARM, 0.9f * glow);
                Meshes.glow(buffer, pose, x + ex, 4.15f, z + ez, WARM, 0.9f * glow);
                Meshes.glow(buffer, pose, x + ex * 0.4f, 4.95f, z + ez * 0.4f, 0xFFF0C0, 0.8f * glow * flicker);
                Meshes.glow(buffer, pose, x - ex * 0.4f, 4.95f, z - ez * 0.4f, 0xFFF0C0, 0.8f * glow * flicker);
            }
        }
        float radius = (float) LanternRhythm.WARMTH;
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float ax = x + Mth.cos(a) * radius;
            float az = z + Mth.sin(a) * radius;
            float bx = x + Mth.cos(b) * radius;
            float bz = z + Mth.sin(b) * radius;
            Meshes.glow(buffer, pose, x, 0, z, WARM, (0.32f + 0.2f * safe) * glow * flicker);
            Meshes.glow(buffer, pose, x, 0, z, WARM, (0.32f + 0.2f * safe) * glow * flicker);
            Meshes.glow(buffer, pose, bx, 0, bz, WARM, (0.04f + 0.2f * safe) * glow);
            Meshes.glow(buffer, pose, ax, 0, az, WARM, (0.04f + 0.2f * safe) * glow);
            if (safe > 0) {
                Meshes.glow(buffer, pose, ax, 0, az, WARM, 0.5f * safe);
                Meshes.glow(buffer, pose, bx, 0, bz, WARM, 0.5f * safe);
                Meshes.glow(buffer, pose, bx, 1.4f * safe, bz, WARM, 0);
                Meshes.glow(buffer, pose, ax, 1.4f * safe, az, WARM, 0);
                Meshes.glow(buffer, pose, bx, 0, bz, WARM, 0.5f * safe);
                Meshes.glow(buffer, pose, ax, 0, az, WARM, 0.5f * safe);
                Meshes.glow(buffer, pose, ax, 1.4f * safe, az, WARM, 0);
                Meshes.glow(buffer, pose, bx, 1.4f * safe, bz, WARM, 0);
            }
        }
    }

    /** Хвиля холоду біжить від берега до середини озера. */
    private static void wave(VertexConsumer buffer, PoseStack.Pose pose, float progress) {
        float front = (ExpanseDimension.RADIUS - 1) * (1 - progress);
        float back = Math.min(ExpanseDimension.RADIUS - 1, front + 7);
        float strong = 0.8f * (1 - progress * progress);
        for (int i = 0; i < SEGMENTS * 2; i++) {
            float a = Mth.PI * i / SEGMENTS;
            float b = Mth.PI * (i + 1) / SEGMENTS;
            float crest = 1.6f + 0.7f * Mth.sin(i * 1.9f);
            Meshes.glow(buffer, pose, Mth.cos(a) * front, 0, Mth.sin(a) * front, COLD, strong);
            Meshes.glow(buffer, pose, Mth.cos(b) * front, 0, Mth.sin(b) * front, COLD, strong);
            Meshes.glow(buffer, pose, Mth.cos(b) * back, 0, Mth.sin(b) * back, COLD, 0);
            Meshes.glow(buffer, pose, Mth.cos(a) * back, 0, Mth.sin(a) * back, COLD, 0);
            Meshes.glow(buffer, pose, Mth.cos(a) * front, 0, Mth.sin(a) * front, COLD, strong);
            Meshes.glow(buffer, pose, Mth.cos(b) * front, 0, Mth.sin(b) * front, COLD, strong);
            Meshes.glow(buffer, pose, Mth.cos(b) * (front + 1), crest, Mth.sin(b) * (front + 1), COLD, 0);
            Meshes.glow(buffer, pose, Mth.cos(a) * (front + 1), crest, Mth.sin(a) * (front + 1), COLD, 0);
        }
    }
}
