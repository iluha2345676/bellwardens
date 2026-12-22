package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.BubbleEntity;

/** Видув: повільна скляна куля ловить ворога, підіймає його й лускає. */
public final class BubbleAbility extends GlassAbility {
    public BubbleAbility(int slot) {
        super(slot, Gesture.BLOW);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(BubbleEntity.create(context));
    }
}
