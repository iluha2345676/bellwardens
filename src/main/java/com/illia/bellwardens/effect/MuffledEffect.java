package com.illia.bellwardens.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Заглушення: істота гірше чує й слабше б'є, а гравець не може кликати здібностей. */
public final class MuffledEffect extends MobEffect {
    public MuffledEffect() {
        super(MobEffectCategory.HARMFUL, 0xE4DDCB);
    }
}
