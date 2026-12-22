package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.post.PostRhythm;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** «Остання адреса»: паперові клапті в повітрі. Листи й скриньки малюють їхні сутності. */
final class PostView implements ExpanseView {
    static final PostView INSTANCE = new PostView();

    private PostView() {}

    @Override
    public int kind() {
        return 4;
    }

    @Override
    public float mood(float age) {
        return PostRhythm.journey(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.10f, 0.14f), Mth.lerp(mood, 0.10f, 0.11f), Mth.lerp(mood, 0.13f, 0.12f), 24, 70);
    }

    @Override
    public Hint hint(float age, boolean own) {
        return age % PostRhythm.PERIOD < PostRhythm.DISPATCH ? null : Hint.of(own ? "post_own" : "post_now", 0xBFD0F0);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.HALL_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (random.nextInt(5) == 0) {
            level.addParticle(ModParticles.PAPER.get(), spot.x, spot.y + 5, spot.z, random.nextGaussian() * 0.04, -0.02, random.nextGaussian() * 0.04);
        }
    }
}
