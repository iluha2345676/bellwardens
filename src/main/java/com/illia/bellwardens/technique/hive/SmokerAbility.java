package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.SmokeCloudEntity;

/** Димар: хмара солодкого диму. Вороги в ній гублять ціль і ледве рухаються. */
public final class SmokerAbility extends HiveAbility {
    public SmokerAbility(int slot) {
        super(slot, Gesture.PUMP);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(SmokeCloudEntity.create(context));
    }
}
