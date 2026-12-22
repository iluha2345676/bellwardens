package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.CuckooEntity;

/** Зозуля: механічна пташка дзьобає ворогів по черзі й повертається до руки. Кожен виток додає один дзьоб. */
public final class CuckooAbility extends ClockAbility {
    public CuckooAbility(int slot) {
        super(slot, Gesture.LAUNCH);
    }

    @Override
    protected void start(AbilityContext context, int coils) {
        context.level().addFreshEntity(CuckooEntity.create(context, coils));
    }
}
