package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.ShallowsEntity;

/** Мілина: неглибока вода навколо гравця. Вороги в ній грузнуть, а свої біжать швидше й не горять. */
public final class ShallowsAbility extends TideAbility {
    public ShallowsAbility(int slot) {
        super(slot, Gesture.PRESS);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(ShallowsEntity.create(context));
    }
}
