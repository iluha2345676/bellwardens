package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Дим пасічника: сонний крок і слабкий замах. */
public final class SmokedEffect extends MobEffect {
    public SmokedEffect() {
        super(MobEffectCategory.HARMFUL, 0xB9B2A4);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("smoked"),
                -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, Bellwardens.id("smoked"),
                -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
