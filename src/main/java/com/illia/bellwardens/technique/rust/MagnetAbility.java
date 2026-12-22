package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.MagnetEntity;

/** Магніт: важка підкова летить у ціль, а тоді збирає докупи ворогів у металі й розкидані речі. */
public final class MagnetAbility extends RustAbility {
    public MagnetAbility(int slot) {
        super(slot, Gesture.BECKON);
    }

    @Override
    protected void build(AbilityContext context) {
        context.level().addFreshEntity(MagnetEntity.create(context));
    }
}
