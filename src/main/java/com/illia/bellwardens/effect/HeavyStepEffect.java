package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Вага якоря: повна стійкість до відкидання, сильніше тяжіння, трохи повільніший крок. */
public final class HeavyStepEffect extends MobEffect {
    public HeavyStepEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x4E9FB8);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, Bellwardens.id("heavy_step"),
                1, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.GRAVITY, Bellwardens.id("heavy_step"),
                0.6, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addAttributeModifier(Attributes.JUMP_STRENGTH, Bellwardens.id("heavy_step"),
                0.35, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("heavy_step"),
                -0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
