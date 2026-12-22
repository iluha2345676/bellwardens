package com.illia.bellwardens.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Кишені, повні брухту. Рівень показує кількість уламків. */
public final class ScrapEffect extends MobEffect {
    public ScrapEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8C8478);
    }
}
