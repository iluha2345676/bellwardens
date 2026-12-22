package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.construct.MakitraEntity;

/** Макітра: пузатий горщик на коротких ногах іде в бій замість гончаря. Нова Макітра замінює попередню. */
public final class MakitraAbility extends ClayAbility {
    public MakitraAbility(int slot) {
        super(slot, Gesture.KNEAD);
    }

    @Override
    public void cast(AbilityContext context) {
        MakitraEntity.dismissAll(context.player());
        context.level().addFreshEntity(MakitraEntity.create(context));
    }
}
