package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clay.WheelRhythm;
import com.mojang.blaze3d.vertex.PoseStack;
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

/** «Гончарня велетнів»: теплий пил, а поки круг крутиться, над підлогою біжить шар мокрої глини. */
final class WorkshopView implements ExpanseView {
    static final WorkshopView INSTANCE = new WorkshopView();
    private static final RenderType WET_CLAY = RenderType.entityTranslucent(Meshes.WHEEL);
    private static final float TURN = 0.05f;

    private WorkshopView() {}

    @Override
    public int kind() {
        return 2;
    }

    @Override
    public float mood(float age) {
        return WheelRhythm.heat(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.15f, 0.50f), Mth.lerp(mood, 0.10f, 0.22f), Mth.lerp(mood, 0.07f, 0.07f),
                Mth.lerp(mood, 22, 18), Mth.lerp(mood, 64, 72));
    }

    @Override
    public Hint hint(float age, boolean own) {
        float phase = age % WheelRhythm.PERIOD;
        if (phase < WheelRhythm.SPIN - 20) {
            return null;
        }
        boolean heat = phase >= WheelRhythm.HEAT;
        return Hint.of(own ? "wheel_own" : heat ? "kiln_soon" : "wheel_now", heat ? 0xFF9A50 : 0xE8B98A);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.WORKSHOP_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (mood(age) > 0.2f) {
            level.addParticle(ModParticles.EMBER.get(), spot.x, spot.y, spot.z, random.nextGaussian() * 0.02, 0.05, 0.06);
        } else if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, spot.x, spot.y + 4, spot.z, 0, 0, 0);
        }
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        float speed = WheelRhythm.speed(age);
        if (speed < 0.01f) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y + 1.03 - camera.y, center.z - camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        float turn = (age % WheelRhythm.PERIOD - WheelRhythm.SPIN) * TURN;
        Meshes.disc(buffers.getBuffer(WET_CLAY), poseStack.last(), ExpanseDimension.RADIUS - 1.2f, 0, turn, 0xFFFFFF,
                0.8f * speed, LightTexture.pack(11, 0));
        buffers.endBatch(WET_CLAY);
        poseStack.popPose();
    }
}
