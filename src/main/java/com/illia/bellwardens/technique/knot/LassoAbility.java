package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.LassoEntity;

/** Аркан: петля ловить ворога, і той мусить бігти за вузлярем. */
public final class LassoAbility extends KnotAbility {
    public LassoAbility(int slot) {
        super(slot, Gesture.TWIRL);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(LassoEntity.create(context));
    }
}
