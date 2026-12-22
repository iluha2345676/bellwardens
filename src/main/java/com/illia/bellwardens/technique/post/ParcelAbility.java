package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.ParcelEntity;

/** Бандероль: перев'язаний пакунок, що важчає, доки лежить. Хто підійде ближче, той його й розпакує. */
public final class ParcelAbility extends PostAbility {
    public ParcelAbility(int slot) {
        super(slot, Gesture.HEAVE);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(ParcelEntity.create(context));
    }
}
