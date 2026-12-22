package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Іржа на броні: захист слабшає, доки вона не обсиплеться. */
public final class CorrodedEffect extends MobEffect {
    public CorrodedEffect() {
        super(MobEffectCategory.HARMFUL, 0xB4622C);
        addAttributeModifier(Attributes.ARMOR, Bellwardens.id("corroded"),
                -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, Bellwardens.id("corroded"),
                -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return ModParticles.RUST.get();
    }
}
