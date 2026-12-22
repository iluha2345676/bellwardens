package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.construct.AlarmClockEntity;

/** Будильник: на коротких ніжках біжить до ворогів і дзвонить. Витки роблять дзвін ширшим. */
public final class AlarmAbility extends ClockAbility {
    public AlarmAbility(int slot) {
        super(slot, Gesture.SET);
    }

    @Override
    protected void start(AbilityContext context, int coils) {
        context.level().addFreshEntity(AlarmClockEntity.create(context, coils));
    }
}
