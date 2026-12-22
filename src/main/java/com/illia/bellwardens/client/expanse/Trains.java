package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.entity.boss.SwitchmanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Потяги «Станції, де не спиняються»: спершу світяться рейки, далі пролітає порожній нічний експрес. */
final class Trains {
    private static final RenderType LIGHT = RenderType.lightning();
    private static final RenderType METAL = RenderType.entityCutoutNoCull(Meshes.IRON);
    private static final RenderType RUSTY = RenderType.entityCutoutNoCull(Meshes.RUSTED);
    private static final int ALERT = 0xFF8A3A;
    private static final int WINDOW = 0xFFD98A;
    private static final int BODY = 0xFF3E5A58;
    private static final int CARS = 4;
    private static final float CAR = SwitchmanEntity.TRAIN_LENGTH / CARS;
    private static final float HALF = 1.6f;
    private static final float EDGE = 42;

    private Trains() {}

    static void render(RenderLevelStageEvent event, Vec3 center, int tracks, float age) {
        float time = age % SwitchmanEntity.TIMETABLE;
        if (time > SwitchmanEntity.NOTICE + SwitchmanEntity.RUN) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (int i = 0; i < SwitchmanEntity.TRACKS.length; i++) {
            if ((tracks & 1 << i) == 0) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(center.x - camera.x, center.y + 1 - camera.y, center.z + SwitchmanEntity.TRACKS[i] - camera.z);
            float front = SwitchmanEntity.trainFront(time);
            warn(buffers.getBuffer(LIGHT), poseStack.last(), Math.min(1, time / SwitchmanEntity.NOTICE), age);
            buffers.endBatch(LIGHT);
            if (front - SwitchmanEntity.TRAIN_LENGTH < EDGE && time > SwitchmanEntity.NOTICE - 4) {
                train(buffers, poseStack, front, age);
            }
            poseStack.popPose();
        }
    }

    /** Смуга вздовж колії, якою біжать вогники назустріч потягу. */
    private static void warn(VertexConsumer buffer, PoseStack.Pose pose, float close, float age) {
        float half = SwitchmanEntity.TRACK_HALF;
        float base = 0.10f + 0.25f * close;
        for (float x = -EDGE; x < EDGE; x += 2) {
            float run = Mth.frac((x - age * 1.6f) / 14);
            float alpha = base + 0.45f * close * run * run;
            strip(buffer, pose, x, x + 2, -half, -half + 0.35f, alpha + 0.2f);
            strip(buffer, pose, x, x + 2, half - 0.35f, half, alpha + 0.2f);
            strip(buffer, pose, x, x + 2, -half, half, alpha * 0.45f);
        }
    }

    private static void strip(VertexConsumer buffer, PoseStack.Pose pose, float x1, float x2, float z1, float z2, float alpha) {
        Meshes.glow(buffer, pose, x1, 0.12f, z1, ALERT, alpha);
        Meshes.glow(buffer, pose, x1, 0.12f, z2, ALERT, alpha);
        Meshes.glow(buffer, pose, x2, 0.12f, z2, ALERT, alpha);
        Meshes.glow(buffer, pose, x2, 0.12f, z1, ALERT, alpha);
    }

    private static void train(MultiBufferSource.BufferSource buffers, PoseStack poseStack, float front, float age) {
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer metal = buffers.getBuffer(METAL);
        for (int car = 0; car < CARS; car++) {
            float to = front - car * CAR;
            float from = to - CAR + 0.5f;
            Meshes.box(metal, pose, from, 0.8f, -HALF, to, 3.6f, HALF, BODY, LightTexture.FULL_BRIGHT);
            Meshes.box(metal, pose, from + 0.2f, 3.6f, -HALF + 0.35f, to - 0.2f, 4.1f, HALF - 0.35f, 0xFF2C3E3E, LightTexture.FULL_BRIGHT);
            Meshes.box(metal, pose, from - 0.5f, 1, -0.3f, from, 1.5f, 0.3f, 0xFF60605C, LightTexture.FULL_BRIGHT);
        }
        // Ніс із відбійником.
        Meshes.box(metal, pose, front, 0.8f, -HALF + 0.3f, front + 0.7f, 3, HALF - 0.3f, 0xFF35504E, LightTexture.FULL_BRIGHT);
        buffers.endBatch(METAL);
        VertexConsumer rusty = buffers.getBuffer(RUSTY);
        Meshes.box(rusty, pose, front + 0.5f, 0.2f, -HALF, front + 1.2f, 0.9f, HALF, -1, LightTexture.FULL_BRIGHT);
        for (int car = 0; car < CARS; car++) {
            float to = front - car * CAR;
            for (float wheel : new float[] {1.6f, 3, CAR - 3.4f, CAR - 2}) {
                Meshes.box(rusty, pose, to - wheel - 0.45f, 0.05f, -HALF + 0.1f, to - wheel + 0.45f, 0.95f, HALF - 0.1f, 0xFFB0A89C, LightTexture.FULL_BRIGHT);
            }
        }
        buffers.endBatch(RUSTY);
        VertexConsumer light = buffers.getBuffer(LIGHT);
        for (int car = 0; car < CARS; car++) {
            float to = front - car * CAR;
            for (int window = 0; window < 4; window++) {
                float x = to - 1.2f - window * 2.1f;
                // Вікна світяться, але за ними нікого.
                float flicker = 0.75f + 0.2f * Mth.sin(age * 0.8f + car * 2 + window);
                for (int side = -1; side <= 1; side += 2) {
                    float z = side * (HALF + 0.02f);
                    Meshes.glow(light, pose, x - 1.4f, 1.9f, z, WINDOW, flicker);
                    Meshes.glow(light, pose, x, 1.9f, z, WINDOW, flicker);
                    Meshes.glow(light, pose, x, 3.1f, z, WINDOW, flicker);
                    Meshes.glow(light, pose, x - 1.4f, 3.1f, z, WINDOW, flicker);
                }
            }
        }
        lamp(light, pose, front + 0.75f, 2.2f);
        buffers.endBatch(LIGHT);
    }

    /** Одна лампа попереду й сніп світла від неї. */
    private static void lamp(VertexConsumer light, PoseStack.Pose pose, float x, float y) {
        for (int i = 0; i < 12; i++) {
            float a = Mth.TWO_PI * i / 12;
            float b = Mth.TWO_PI * (i + 1) / 12;
            Meshes.glow(light, pose, x, y, 0, 0xFFF3D0, 1);
            Meshes.glow(light, pose, x, y + Mth.cos(a) * 0.55f, Mth.sin(a) * 0.55f, 0xFFF3D0, 0.9f);
            Meshes.glow(light, pose, x, y + Mth.cos(b) * 0.55f, Mth.sin(b) * 0.55f, 0xFFF3D0, 0.9f);
            Meshes.glow(light, pose, x, y, 0, 0xFFF3D0, 1);
            Meshes.glow(light, pose, x, y + Mth.cos(a) * 0.5f, Mth.sin(a) * 0.5f, 0xFFE2A0, 0.3f);
            Meshes.glow(light, pose, x, y + Mth.cos(b) * 0.5f, Mth.sin(b) * 0.5f, 0xFFE2A0, 0.3f);
            Meshes.glow(light, pose, x + 12, y + Mth.cos(b) * 2 - 0.4f, Mth.sin(b) * 2.2f, 0xFFE2A0, 0);
            Meshes.glow(light, pose, x + 12, y + Mth.cos(a) * 2 - 0.4f, Mth.sin(a) * 2.2f, 0xFFE2A0, 0);
        }
    }
}
