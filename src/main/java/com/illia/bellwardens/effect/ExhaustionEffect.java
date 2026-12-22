package com.illia.bellwardens.effect;

import com.illia.bellwardens.Bellwardens;
import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.EffectCure;

/** Виснаження: сповільнює на 40% і не знімається молоком. */
public final class ExhaustionEffect extends MobEffect {
    public ExhaustionEffect() {
        super(MobEffectCategory.HARMFUL, 0x5C6B66);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Bellwardens.id("exhaustion"),
                -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
        cures.clear();
    }
}
