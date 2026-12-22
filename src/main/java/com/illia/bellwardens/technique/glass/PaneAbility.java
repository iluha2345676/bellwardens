package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.PaneEntity;

/** Шибка: скляний щит у рамі, що відсилає снаряди назад. Останній снаряд її розбиває. */
public final class PaneAbility extends GlassAbility {
    public PaneAbility(int slot) {
        super(slot, Gesture.FRAME);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(PaneEntity.create(context));
    }
}
