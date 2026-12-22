package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Змащені суглоби: крок і замах швидші. */
public final class OiledEffect extends MobEffect {
    public OiledEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE8B64A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("oiled"),
                0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, Bellwardens.id("oiled"),
                0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
