package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.EavesEntity;

/** Стріха: над обраним місцем нависає засніжений дах із бурульками, і вони зриваються на тих, хто під ним проходить. */
public final class EavesAbility extends RimeAbility {
    public EavesAbility(int slot) {
        super(slot, Gesture.HANG);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(EavesEntity.create(context));
    }
}
