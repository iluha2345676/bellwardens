package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Мотузки на тілі: кожна петля вкорочує крок і стрибок. */
public final class TangledEffect extends MobEffect {
    public TangledEffect() {
        super(MobEffectCategory.HARMFUL, 0xA33F4A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("tangled"),
                -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, Bellwardens.id("tangled"),
                -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return ModParticles.THREAD.get();
    }
}
