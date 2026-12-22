package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Глиняна сорочка: броня й стійкість до відкидання. Обпалена (другий рівень) захищає вдвічі краще. */
public final class ClayCoatEffect extends MobEffect {
    public ClayCoatEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC9824F);
        addAttributeModifier(Attributes.ARMOR, Bellwardens.id("clay_coat"),
                4, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, Bellwardens.id("clay_coat"),
                0.4, AttributeModifier.Operation.ADD_VALUE);
    }
}
