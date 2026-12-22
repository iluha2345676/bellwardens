package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.construct.KilnEntity;

/** Піч: виростає із землі й дихає жаром. Глина на ворогах твердіє, а Макітра й сорочка стають міцнішими. */
public final class KilnAbility extends ClayAbility {
    public KilnAbility(int slot) {
        super(slot, Gesture.STOKE);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(KilnEntity.create(context));
    }
}
