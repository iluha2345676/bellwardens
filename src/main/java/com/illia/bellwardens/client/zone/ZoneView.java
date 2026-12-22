package com.illia.bellwardens.client.zone;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.render.Meshes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Малює тишу: вовняний туман стелиться по землі, а по межі стоїть його низьке кільце. */
public final class ZoneView {
    // Шейдер істот відкидає майже прозорі точки, і туман зникав би. Шейдер променя маяка лишає їх.
    private static final RenderType PUFF = RenderType.beaconBeam(Bellwardens.id("textures/entity/mist.png"), true);
    private static final RenderType WALL = RenderType.beaconBeam(Bellwardens.id("textures/entity/mist_wall.png"), true);
    private static final int STEP = 4;
    private static final int SIGHT = 32;
    private static final float HEIGHT = 2.4f;

    private ZoneView() {}

    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ClientZone.state() == null || minecraft.level == null) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        float time = minecraft.level.getGameTime() % 24000 + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        int shade = Math.round(255 * Math.min(1, ClientZone.light() * 0.96f));
        ring(buffers.getBuffer(WALL), poseStack.last(), minecraft.level, camera, time, shade);
        buffers.endBatch(WALL);
        puffs(buffers.getBuffer(PUFF), poseStack.last(), minecraft.level, camera, time, shade);
        buffers.endBatch(PUFF);
        poseStack.popPose();
    }

    /** Висота землі під туманом. Далеко від середини по висоті туману немає: тоді повертає середину. */
    private static float ground(ClientLevel level, float x, float z) {
        int middle = ClientZone.state().center().getY();
        return Mth.clamp(level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)), middle - 14, middle + 14);
    }

    private static int tint(int shade, float alpha) {
        return Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | shade << 16 | shade << 8 | Math.min(255, shade + 4);
    }

    /** Кільце з м'яких смуг, що повільно пливуть у різні боки. */
    private static void ring(VertexConsumer buffer, PoseStack.Pose pose, ClientLevel level, Vec3 camera, float time, int shade) {
        float cx = ClientZone.state().center().getX() + 0.5f;
        float cz = ClientZone.state().center().getZ() + 0.5f;
        float radius = ClientZone.radius();
        int parts = Math.max(16, Math.round(radius * 1.6f));
        for (int layer = 0; layer < 2; layer++) {
            float away = radius - layer * 1.3f;
            float drift = time * (layer == 0 ? 0.0011f : -0.0008f);
            for (int i = 0; i < parts; i++) {
                float a = Mth.TWO_PI * i / parts;
                float b = Mth.TWO_PI * (i + 1) / parts;
                float ax = cx + Mth.cos(a) * away;
                float az = cz + Mth.sin(a) * away;
                float bx = cx + Mth.cos(b) * away;
                float bz = cz + Mth.sin(b) * away;
                // Зблизька стіна тане, щоб не заступати очі.
                float near = Mth.clamp(((float) Math.hypot(ax - camera.x, az - camera.z) - 2) / 7, 0, 1);
                int color = tint(shade, ClientZone.presence() * (0.5f - 0.16f * layer) * near);
                float ay = ground(level, ax, az) - 0.4f;
                float by = ground(level, bx, bz) - 0.4f;
                float u = 5f * i / parts + drift * 5;
                float v = 5f * (i + 1) / parts + drift * 5;
                // Промінь маяка видно лише з одного боку, тож кожен клапоть має виворіт.
                Meshes.lit(buffer, pose, ax, ay, az, u, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, bx, by, bz, v, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, bx, by + HEIGHT, bz, v, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, ax, ay + HEIGHT, az, u, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, ax, ay + HEIGHT, az, u, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, bx, by + HEIGHT, bz, v, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, bx, by, bz, v, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, ax, ay, az, u, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
            }
        }
    }

    /** Клапті туману лежать на землі й дихають. */
    private static void puffs(VertexConsumer buffer, PoseStack.Pose pose, ClientLevel level, Vec3 camera, float time, int shade) {
        int firstX = Mth.floor((camera.x - SIGHT) / STEP);
        int firstZ = Mth.floor((camera.z - SIGHT) / STEP);
        int cells = 2 * SIGHT / STEP;
        for (int i = 0; i <= cells; i++) {
            for (int k = 0; k <= cells; k++) {
                int seed = Mth.murmurHash3Mixer((firstX + i) * 7349 + (firstZ + k) * 9151);
                float phase = (seed & 255) / 255f * Mth.TWO_PI;
                float x = (firstX + i) * STEP + (seed >> 8 & 3) + 1.2f * Mth.sin(time * 0.011f + phase);
                float z = (firstZ + k) * STEP + (seed >> 10 & 3) + 1.2f * Mth.cos(time * 0.009f + phase);
                float inside = ClientZone.radius() - ClientZone.distance(new Vec3(x, 0, z));
                float away = (float) Math.hypot(x - camera.x, z - camera.z);
                float alpha = ClientZone.presence() * Mth.clamp(inside / 4, 0, 1) * Mth.clamp((SIGHT - away) / 8, 0, 1)
                        * (0.42f + 0.16f * Mth.sin(time * 0.03f + phase * 3));
                if (alpha < 0.02f) {
                    continue;
                }
                float size = 3.6f + (seed >> 12 & 3) * 0.5f;
                float y = ground(level, x, z) + 0.22f + (seed >> 14 & 3) * 0.13f;
                float cos = Mth.cos(phase) * size;
                float sin = Mth.sin(phase) * size;
                int color = tint(shade, alpha);
                Meshes.lit(buffer, pose, x + cos, y, z + sin, 0, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, x - sin, y, z + cos, 1, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, x - cos, y, z - sin, 1, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, x + sin, y, z - cos, 0, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, x + sin, y, z - cos, 0, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, x - cos, y, z - sin, 1, 1, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, x - sin, y, z + cos, 1, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
                Meshes.lit(buffer, pose, x + cos, y, z + sin, 0, 0, 0, 1, 0, color, LightTexture.FULL_BRIGHT);
            }
        }
    }
}
