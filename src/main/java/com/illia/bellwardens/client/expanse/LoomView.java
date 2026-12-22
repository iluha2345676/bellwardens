package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.knot.LoomRhythm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** «Ткацький стан»: над смугами, що мають піднятися, тягнуться світні нитки, а після удару над полотном летить бердо. */
final class LoomView implements ExpanseView {
    static final LoomView INSTANCE = new LoomView();
    private static final RenderType LIGHT = RenderType.lightning();
    private static final int PALE = 0xFFEBC4;
    private static final int RED = 0xFF5A62;
    private static final float REACH = ExpanseDimension.RADIUS - 1;

    private LoomView() {}

    @Override
    public int kind() {
        return 3;
    }

    @Override
    public float mood(float age) {
        return LoomRhythm.lift(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.13f, 0.20f), Mth.lerp(mood, 0.055f, 0.065f), Mth.lerp(mood, 0.07f, 0.075f), 20, 62);
    }

    @Override
    public Hint hint(float age, boolean own) {
        if (age % LoomRhythm.PERIOD < LoomRhythm.LIFT) {
            return null;
        }
        boolean red = LoomRhythm.lifted((int) age) == 1;
        return Hint.of(own ? "loom_own" : red ? "loom_red" : "loom_white", red ? 0xFF8A8A : 0xFFF0D8);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.LOOM_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (random.nextInt(8) == 0) {
            level.addParticle(ModParticles.THREAD.get(), spot.x, spot.y + 3, spot.z, random.nextGaussian() * 0.02, -0.01, random.nextGaussian() * 0.02);
        }
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y + 1.04 - camera.y, center.z - camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(LIGHT);
        PoseStack.Pose pose = poseStack.last();
        float lift = LoomRhythm.lift(age);
        if (lift > 0) {
            strips(buffer, pose, LoomRhythm.lifted((int) age), lift, age);
        }
        float swept = age % LoomRhythm.PERIOD / LoomRhythm.SWEEP;
        if (age >= LoomRhythm.PERIOD && swept < 1) {
            beater(buffer, pose, swept);
        }
        buffers.endBatch(LIGHT);
        poseStack.popPose();
    }

    /** Піднята смуга світиться, а від неї вгору біжать нитки. */
    private static void strips(VertexConsumer buffer, PoseStack.Pose pose, int lifted, float lift, float age) {
        int color = lifted == 1 ? RED : PALE;
        float strong = Math.min(1, lift * 2.5f);
        for (int strip = -7; strip <= 7; strip++) {
            float from = strip * LoomRhythm.STRIP - LoomRhythm.STRIP / 2f - 0.5f;
            float middle = from + LoomRhythm.STRIP / 2f;
            float half = Mth.sqrt(Math.max(0, REACH * REACH - middle * middle));
            if (LoomRhythm.strip(middle) != lifted || half < 1) {
                continue;
            }
            float to = from + LoomRhythm.STRIP;
            Meshes.glow(buffer, pose, -half, 0, from, color, 0.30f * strong);
            Meshes.glow(buffer, pose, half, 0, from, color, 0.30f * strong);
            Meshes.glow(buffer, pose, half, 0, to, color, 0.30f * strong);
            Meshes.glow(buffer, pose, -half, 0, to, color, 0.30f * strong);
            for (float x = -half; x <= half; x += 2) {
                float height = (2.5f + 9 * lift) * strong;
                float wave = 0.06f * Mth.sin(age * 0.5f + x);
                for (float z = from; z <= to; z += LoomRhythm.STRIP) {
                    thread(buffer, pose, x + wave, z, height, color, 0.75f * strong);
                }
            }
        }
    }

    private static void thread(VertexConsumer buffer, PoseStack.Pose pose, float x, float z, float height, int color, float alpha) {
        float half = 0.035f;
        Meshes.glow(buffer, pose, x - half, 0, z, color, alpha);
        Meshes.glow(buffer, pose, x + half, 0, z, color, alpha);
        Meshes.glow(buffer, pose, x + half, height, z, color, 0);
        Meshes.glow(buffer, pose, x - half, height, z, color, 0);
        Meshes.glow(buffer, pose, x, 0, z - half, color, alpha);
        Meshes.glow(buffer, pose, x, 0, z + half, color, alpha);
        Meshes.glow(buffer, pose, x, height, z + half, color, 0);
        Meshes.glow(buffer, pose, x, height, z - half, color, 0);
    }

    /** Бердо: гребінь зі світла, що за пів секунди пролітає над усім полотном. */
    private static void beater(VertexConsumer buffer, PoseStack.Pose pose, float swept) {
        float x = Mth.lerp(swept, -REACH, REACH);
        float half = Mth.sqrt(Math.max(0, REACH * REACH - x * x));
        for (float z = -half; z <= half; z += 0.5f) {
            Meshes.glow(buffer, pose, x, 0, z - 0.09f, 0xFFF3DC, 0.9f);
            Meshes.glow(buffer, pose, x, 0, z + 0.09f, 0xFFF3DC, 0.9f);
            Meshes.glow(buffer, pose, x, 5, z + 0.09f, 0xF0B04E, 0.35f);
            Meshes.glow(buffer, pose, x, 5, z - 0.09f, 0xF0B04E, 0.35f);
        }
        Meshes.glow(buffer, pose, x, 0.02f, -half, 0xFFF3DC, 0.6f);
        Meshes.glow(buffer, pose, x, 0.02f, half, 0xFFF3DC, 0.6f);
        Meshes.glow(buffer, pose, x - 4, 0.02f, half, 0xFFF3DC, 0);
        Meshes.glow(buffer, pose, x - 4, 0.02f, -half, 0xFFF3DC, 0);
    }
}
