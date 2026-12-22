package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.AnchorEntity;

/** Якір: летить дугою, чіпляє ворога й не дає йому відійти далі, ніж пускає ланцюг. */
public final class AnchorAbility extends TideAbility {
    public AnchorAbility(int slot) {
        super(slot, Gesture.THROW);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(AnchorEntity.create(context));
    }
}
