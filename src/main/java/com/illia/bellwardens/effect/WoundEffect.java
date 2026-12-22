package com.illia.bellwardens.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Накручена пружина. Рівень показує кількість витків. */
public final class WoundEffect extends MobEffect {
    public WoundEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC79A3A);
    }
}
