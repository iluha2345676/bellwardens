package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.BeeMesh;
import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.hive.CombRhythm;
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

/** «Вулик літа»: чарунки, куди прямує рій, наливаються світлом, а тоді в них влітають сотні бджіл. */
final class CombView implements ExpanseView {
    static final CombView INSTANCE = new CombView();
    private static final RenderType LIGHT = RenderType.lightning();
    private static final int HONEY = 0xFFB52E;
    private static final int BEES_PER_CELL = 9;
    /** Скільки тіків рій вирує над підлогою, перш ніж піднятися. */
    private static final float STAY = 22;

    private CombView() {}

    @Override
    public int kind() {
        return 6;
    }

    @Override
    public float mood(float age) {
        return CombRhythm.warning(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.42f, 0.50f), Mth.lerp(mood, 0.27f, 0.29f), Mth.lerp(mood, 0.08f, 0.06f), 26, 74);
    }

    @Override
    public Hint hint(float age, boolean own) {
        return age % CombRhythm.PERIOD < CombRhythm.WARN ? null : Hint.of(own ? "comb_own" : "comb_warn", 0xFFE08A);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.COMB_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (random.nextInt(3) == 0) {
            level.addParticle(ModParticles.POLLEN.get(), spot.x, spot.y + 1, spot.z, random.nextGaussian() * 0.02, 0.01, random.nextGaussian() * 0.02);
        }
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y + 1.03 - camera.y, center.z - camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        int next = (int) age / CombRhythm.PERIOD;
        float phase = age % CombRhythm.PERIOD;
        if (next > 0) {
            bees(buffers, poseStack, next - 1, phase, age);
        }
        float warning = CombRhythm.warning(age);
        if (warning > 0) {
            VertexConsumer light = buffers.getBuffer(LIGHT);
            for (int cell = 0; cell < CombRhythm.CELLS; cell++) {
                if (CombRhythm.isSwarmed(next, cell)) {
                    hexagon(light, poseStack.last(), cell, warning, age);
                }
            }
            buffers.endBatch(LIGHT);
        }
        poseStack.popPose();
    }

    /** Світло наповнює чарунку від стінок до середини, а її стінки ростуть угору. */
    private static void hexagon(VertexConsumer buffer, PoseStack.Pose pose, int cell, float warning, float age) {
        float x = (float) CombRhythm.x(cell);
        float z = (float) CombRhythm.z(cell);
        float outer = (float) CombRhythm.SIZE - 0.35f;
        float inner = outer * (1 - warning);
        float pulse = 0.75f + 0.25f * Mth.sin(age * 0.9f + cell);
        float height = 0.4f + 2.2f * warning;
        for (int i = 0; i < 6; i++) {
            float a = (i + 0.5f) * Mth.TWO_PI / 6;
            float b = (i + 1.5f) * Mth.TWO_PI / 6;
            Meshes.glow(buffer, pose, x + Mth.cos(a) * outer, 0, z + Mth.sin(a) * outer, HONEY, 0.6f * pulse);
            Meshes.glow(buffer, pose, x + Mth.cos(b) * outer, 0, z + Mth.sin(b) * outer, HONEY, 0.6f * pulse);
            Meshes.glow(buffer, pose, x + Mth.cos(b) * inner, 0, z + Mth.sin(b) * inner, HONEY, 0.25f * pulse);
            Meshes.glow(buffer, pose, x + Mth.cos(a) * inner, 0, z + Mth.sin(a) * inner, HONEY, 0.25f * pulse);
            Meshes.glow(buffer, pose, x + Mth.cos(a) * outer, 0, z + Mth.sin(a) * outer, HONEY, 0.5f * pulse);
            Meshes.glow(buffer, pose, x + Mth.cos(b) * outer, 0, z + Mth.sin(b) * outer, HONEY, 0.5f * pulse);
            Meshes.glow(buffer, pose, x + Mth.cos(b) * outer, height, z + Mth.sin(b) * outer, HONEY, 0);
            Meshes.glow(buffer, pose, x + Mth.cos(a) * outer, height, z + Mth.sin(a) * outer, HONEY, 0);
        }
    }

    /** Рій у чарунках попереднього удару: спершу вирує внизу, потім здіймається й чекає наступного польоту. */
    private static void bees(MultiBufferSource.BufferSource buffers, PoseStack poseStack, int beat, float phase, float age) {
        float dive = Mth.clamp(phase / 5, 0, 1);
        float rise = Mth.clamp((phase - STAY) / 20, 0, 1);
        float base = Mth.lerp(dive, 8, 0.4f) + 7 * rise * rise;
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer buffer = buffers.getBuffer(pass == 0 ? BeeMesh.BODY : BeeMesh.WINGS);
            for (int cell = 0; cell < CombRhythm.CELLS; cell++) {
                for (int i = 0; i < BEES_PER_CELL && CombRhythm.isSwarmed(beat, cell); i++) {
                    float turn = age * (0.16f + 0.02f * (i % 4)) * (i % 2 == 0 ? 1 : -1) + i * 2.4f + cell;
                    float radius = (float) CombRhythm.SIZE * (0.2f + 0.62f * ((i * 5 + cell) % 7) / 6);
                    float x = (float) CombRhythm.x(cell) + Mth.cos(turn) * radius;
                    float z = (float) CombRhythm.z(cell) + Mth.sin(turn) * radius;
                    float y = base + 0.32f * i + 0.3f * Mth.sin(age * 0.2f + i);
                    float yaw = (float) Math.toDegrees(turn) + (i % 2 == 0 ? 0 : 180);
                    if (pass == 0) {
                        BeeMesh.body(buffer, poseStack, x, y, z, yaw, 2.2f);
                    } else {
                        BeeMesh.wings(buffer, poseStack, x, y, z, yaw, 2.2f, age + i);
                    }
                }
            }
            buffers.endBatch(pass == 0 ? BeeMesh.BODY : BeeMesh.WINGS);
        }
    }
}
