package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.GearEntity;

/** Шестерня: котиться землею, збиває ворогів і відскакує від стін. */
public final class GearAbility extends ClockAbility {
    public GearAbility(int slot) {
        super(slot, Gesture.ROLL);
    }

    @Override
    protected void start(AbilityContext context, int coils) {
        context.level().addFreshEntity(GearEntity.create(context, Spring.stretch(context.stats().duration(), coils)));
    }
}
