package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.ClayLumpEntity;

/** Глевка грудка: летить дугою, розляпується й налипає на всіх, хто поруч. */
public final class ClayLumpAbility extends ClayAbility {
    public ClayLumpAbility(int slot) {
        super(slot, Gesture.LOB);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(ClayLumpEntity.create(context));
    }
}
