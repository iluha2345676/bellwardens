package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.LightRayRenderer;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.glass.WindowRhythm;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** «Тисяча вікон»: синя темрява, у якій повільно кружляють порошинки світла. Вікна малюють їхні сутності. */
final class WindowView implements ExpanseView {
    static final WindowView INSTANCE = new WindowView();

    private WindowView() {}

    @Override
    public int kind() {
        return 1;
    }

    @Override
    public float mood(float age) {
        return WindowRhythm.charge(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.045f, 0.09f), Mth.lerp(mood, 0.055f, 0.08f), Mth.lerp(mood, 0.11f, 0.11f), 18, 58);
    }

    @Override
    public Hint hint(float age, boolean own) {
        return age % WindowRhythm.PERIOD < WindowRhythm.AIM ? null : Hint.of(own ? "ray_own" : "ray_soon", 0xFFE0A0);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.WINDOW_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.END_ROD, spot.x, spot.y + 1, spot.z, random.nextGaussian() * 0.01, -0.01, random.nextGaussian() * 0.01);
        }
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        LightRayRenderer.renderAll(event, partialTick);
    }
}
