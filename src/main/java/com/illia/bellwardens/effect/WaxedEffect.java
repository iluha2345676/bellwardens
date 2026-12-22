package com.illia.bellwardens.effect;

import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

/** Воскові чарунки на тілі. Рівень показує, скільки ударів вони ще спинять. */
public final class WaxedEffect extends MobEffect {
    public WaxedEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF2B93C);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return ModParticles.WAX.get();
    }
}
