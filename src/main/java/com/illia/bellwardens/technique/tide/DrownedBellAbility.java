package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.DrownedBellEntity;

/** Затонулий дзвін: піднімається з-під землі й б'є тричі, а під час припливу чотири рази. */
public final class DrownedBellAbility extends TideAbility {
    public DrownedBellAbility(int slot) {
        super(slot, Gesture.TOLL);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(DrownedBellEntity.create(context, TideCycle.isHigh(context.level()) ? 4 : 3));
    }
}
