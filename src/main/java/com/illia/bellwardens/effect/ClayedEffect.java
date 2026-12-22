package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Сира глина на тілі: кожен шар робить крок важчим, а жар перетворить її на шкаралупу. */
public final class ClayedEffect extends MobEffect {
    public ClayedEffect() {
        super(MobEffectCategory.HARMFUL, 0xB8693C);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("clayed"),
                -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return ModParticles.CLAY.get();
    }
}
