package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.PendulumEntity;

/** Маятник: стає там, куди дивиться гравець, і гойдає важкий тягар упоперек дороги. */
public final class PendulumAbility extends ClockAbility {
    public PendulumAbility(int slot) {
        super(slot, Gesture.SWAY);
    }

    @Override
    protected void start(AbilityContext context, int coils) {
        context.level().addFreshEntity(PendulumEntity.create(context, Spring.stretch(context.stats().duration(), coils)));
    }
}
