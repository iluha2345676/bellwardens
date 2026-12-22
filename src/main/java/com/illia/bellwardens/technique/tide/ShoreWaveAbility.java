package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.ShoreWaveEntity;

/** Берегова хвиля: вал води котиться по землі, б'є ворогів і несе їх із собою. */
public final class ShoreWaveAbility extends TideAbility {
    public ShoreWaveAbility(int slot) {
        super(slot, Gesture.SWEEP);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(ShoreWaveEntity.create(context));
    }
}
