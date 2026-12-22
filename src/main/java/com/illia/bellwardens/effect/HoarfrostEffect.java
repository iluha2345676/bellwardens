package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Іній на зброї: удар важчий і студить. */
public final class HoarfrostEffect extends MobEffect {
    public HoarfrostEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xD4ECF6);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, Bellwardens.id("hoarfrost"), 2, AttributeModifier.Operation.ADD_VALUE);
    }
}
