package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Грузнути в мілині: повільний крок і низький стрибок. */
public final class WadingEffect extends MobEffect {
    public WadingEffect() {
        super(MobEffectCategory.HARMFUL, 0x3C6E78);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("wading"),
                -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, Bellwardens.id("wading"),
                -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
