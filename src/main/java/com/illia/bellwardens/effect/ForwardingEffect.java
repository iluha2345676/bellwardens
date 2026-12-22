package com.illia.bellwardens.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Переадресація: частину отриманої шкоди забирають листи (PostEvents). */
public final class ForwardingEffect extends MobEffect {
    public ForwardingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x86A4D6);
    }
}
