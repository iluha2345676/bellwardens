package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.BeamEntity;

/** Балка: двотавр падає впоперек дороги й лишається перешкодою. */
public final class BeamAbility extends RustAbility {
    public BeamAbility(int slot) {
        super(slot, Gesture.HOIST);
    }

    @Override
    protected void build(AbilityContext context) {
        context.level().addFreshEntity(BeamEntity.create(context));
    }
}
