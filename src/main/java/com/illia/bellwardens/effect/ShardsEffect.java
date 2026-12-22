package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Скалки в тілі: кожна трохи заважає рухатися й чекає на спів келиха. */
public final class ShardsEffect extends MobEffect {
    public ShardsEffect() {
        super(MobEffectCategory.HARMFUL, 0x8FD6D2);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("shards"),
                -0.04, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return ModParticles.SHARD.get();
    }
}
