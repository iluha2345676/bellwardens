package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Череп'яна шкаралупа: істота ледве ворушиться, доки перший удар її не розіб'є (ClayEvents). */
public final class BakedEffect extends MobEffect {
    public BakedEffect() {
        super(MobEffectCategory.HARMFUL, 0xD98A4E);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("baked"),
                -0.9, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.JUMP_STRENGTH, Bellwardens.id("baked"),
                -1, AttributeModifier.Operation.ADD_VALUE);
    }
}
