package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.NetEntity;

/** Невід: сітка розгортається в польоті й накриває всіх, на кого впаде. */
public final class NetAbility extends KnotAbility {
    public NetAbility(int slot) {
        super(slot, Gesture.FLING);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(NetEntity.create(context));
    }
}
