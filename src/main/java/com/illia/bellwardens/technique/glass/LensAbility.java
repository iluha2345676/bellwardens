package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.LensEntity;

/** Лінза: збирає світло в одну точку на землі й веде її за найближчим ворогом. */
public final class LensAbility extends GlassAbility {
    public LensAbility(int slot) {
        super(slot, Gesture.FRAME);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(LensEntity.create(context));
    }
}
