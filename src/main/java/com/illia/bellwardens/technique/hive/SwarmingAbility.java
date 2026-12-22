package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.BeeBallEntity;

/** Роїння: рій осідає на ворогові, жалить його, а тоді перелітає на сусіда. */
public final class SwarmingAbility extends HiveAbility {
    private static final int EXTRA_HOPS = 2;

    public SwarmingAbility(int slot) {
        super(slot, Gesture.SCATTER);
    }

    @Override
    public void cast(AbilityContext context) {
        int bees = Swarm.send(context.player(), Swarm.MAX);
        context.level().addFreshEntity(BeeBallEntity.create(context, EXTRA_HOPS + bees / 3));
    }
}
