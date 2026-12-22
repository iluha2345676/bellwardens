package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.PottersWheelEntity;

/** Гончарний круг: крутиться просто в землі, збирає ворогів до середини й обмазує глиною. */
public final class PottersWheelAbility extends ClayAbility {
    public PottersWheelAbility(int slot) {
        super(slot, Gesture.SPIN);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(PottersWheelEntity.create(context));
    }
}
