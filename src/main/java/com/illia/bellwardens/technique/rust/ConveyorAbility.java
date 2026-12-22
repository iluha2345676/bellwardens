package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.ConveyorEntity;

/** Конвеєр: стрічка везе всіх, хто на неї став, до валків у кінці. */
public final class ConveyorAbility extends RustAbility {
    public ConveyorAbility(int slot) {
        super(slot, Gesture.CRANK);
    }

    @Override
    protected void build(AbilityContext context) {
        context.level().addFreshEntity(ConveyorEntity.create(context));
    }
}
