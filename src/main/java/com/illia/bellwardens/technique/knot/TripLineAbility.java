package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.TripLineEntity;

/** Перечіпка: линва над самою землею від ніг вузляра до місця, куди він дивиться. */
public final class TripLineAbility extends KnotAbility {
    public TripLineAbility(int slot) {
        super(slot, Gesture.STRETCH);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(TripLineEntity.create(context));
    }
}
