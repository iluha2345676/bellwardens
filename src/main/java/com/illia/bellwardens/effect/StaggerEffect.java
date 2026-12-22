package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Приголомшення дзвоном: істота ледве рухається. Моби в цьому стані ще й не завдають ударів (CombatEvents). */
public final class StaggerEffect extends MobEffect {
    public StaggerEffect() {
        super(MobEffectCategory.HARMFUL, 0xF0B04E);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("stagger"),
                -0.85, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, Bellwardens.id("stagger"),
                -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
