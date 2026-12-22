package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.WaterMesh;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.tide.SeaMemory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** «Дно без моря»: поверхня води опускається з-під кораблів до голів і зникає з ударом дзвона. */
final class SeaView implements ExpanseView {
    static final SeaView INSTANCE = new SeaView();
    private static final int CELLS = 14;
    private static final float CELL = 6;
    private static final float HIGH = 30;
    private static final float LOW = 12.5f;

    private SeaView() {}

    @Override
    public int kind() {
        return 0;
    }

    @Override
    public float mood(float age) {
        return SeaMemory.level(age);
    }

    /** Сухе дно видно далеко, а вода ховає все за кілька кроків. */
    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.075f, 0.05f), Mth.lerp(mood, 0.18f, 0.32f), Mth.lerp(mood, 0.19f, 0.36f),
                Mth.lerp(mood, 10, 1), Mth.lerp(mood, 46, 30));
    }

    @Override
    public Hint hint(float age, boolean own) {
        float phase = age % SeaMemory.PERIOD;
        if (phase < SeaMemory.WARNING) {
            return null;
        }
        boolean flooded = phase >= SeaMemory.SURGE;
        return Hint.of(own ? "sea_own" : flooded ? "sea_now" : "sea_soon", flooded ? 0xF0B04E : 0x9FE0DC);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.SEABED_AMBIENT.get();
    }

    /** Насухо літає пил, у воді здіймаються краплі. */
    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (mood(age) > 0.5f) {
            for (int i = 0; i < 5; i++) {
                level.addParticle(ModParticles.DROPLET.get(), spot.x + random.nextGaussian() * 3, spot.y, spot.z + random.nextGaussian() * 3, 0, 0.18, 0);
            }
        } else {
            level.addParticle(ParticleTypes.WHITE_ASH, spot.x, spot.y + 4, spot.z, 0, 0, 0);
        }
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        float sea = mood(age);
        if (sea < 0.01f) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y + Mth.lerp(sea, HIGH, LOW) - camera.y, center.z - camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(WaterMesh.RENDER_TYPE);
        float time = (Minecraft.getInstance().level.getGameTime() % 100000) + partialTick;
        for (int x = -CELLS / 2; x < CELLS / 2; x++) {
            for (int z = -CELLS / 2; z < CELLS / 2; z++) {
                point(buffer, poseStack.last(), x, z, time, sea);
                point(buffer, poseStack.last(), x + 1, z, time, sea);
                point(buffer, poseStack.last(), x + 1, z + 1, time, sea);
                point(buffer, poseStack.last(), x, z + 1, time, sea);
            }
        }
        buffers.endBatch(WaterMesh.RENDER_TYPE);
        poseStack.popPose();
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, int cellX, int cellZ, float time, float sea) {
        float x = cellX * CELL;
        float z = cellZ * CELL;
        float edge = Mth.clamp(1.15f - Mth.sqrt(x * x + z * z) / (CELLS * CELL / 2), 0, 1);
        float y = 0.7f * Mth.sin(x * 0.25f + time * 0.11f) + 0.5f * Mth.cos(z * 0.31f - time * 0.08f);
        WaterMesh.vertex(buffer, pose, x, y, z, x * 0.09f + time * 0.004f, z * 0.09f - time * 0.003f,
                0x8FE0D8, sea * edge * 0.75f);
    }
}
