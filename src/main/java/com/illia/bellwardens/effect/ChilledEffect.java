package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Холод у кістках. Кожен рівень забирає трохи швидкості, але спинити зовсім не може. */
public final class ChilledEffect extends MobEffect {
    public ChilledEffect() {
        super(MobEffectCategory.HARMFUL, 0x9CCBE6);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("chilled"),
                -0.12, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, Bellwardens.id("chilled"),
                -0.08, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return ModParticles.FLAKE.get();
    }
}
