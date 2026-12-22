package com.illia.bellwardens.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Марка: істота стала адресатом. Саму марку над головою малює StampEntity. */
public final class StampedEffect extends MobEffect {
    public StampedEffect() {
        super(MobEffectCategory.HARMFUL, 0x4A6FA8);
    }
}
