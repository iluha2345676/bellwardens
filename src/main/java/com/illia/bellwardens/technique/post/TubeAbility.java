package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.construct.CapsuleEntity;

/** Пневмопошта: мідна капсула несе гравця до його скриньки, а без скриньки до місця, куди він дивиться. */
public final class TubeAbility extends PostAbility {
    public TubeAbility(int slot) {
        super(slot, Gesture.DISPATCH);
    }

    @Override
    public void cast(AbilityContext context) {
        CapsuleEntity.launch(context);
    }
}
