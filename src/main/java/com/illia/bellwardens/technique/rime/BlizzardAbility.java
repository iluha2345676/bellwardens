package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.BlizzardEntity;

/** Завірюха: снігова стіна поволі суне вперед, збиває стріли й заступає ворогам огляд. */
public final class BlizzardAbility extends RimeAbility {
    public BlizzardAbility(int slot) {
        super(slot, Gesture.WHIRL);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(BlizzardEntity.create(context));
    }
}
