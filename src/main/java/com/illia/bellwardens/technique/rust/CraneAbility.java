package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.CraneEntity;

/** Кран: гак підхоплює ворога, переносить туди, куди дивиться гравець, і впускає. */
public final class CraneAbility extends RustAbility {
    public CraneAbility(int slot) {
        super(slot, Gesture.HOOK);
    }

    @Override
    protected void build(AbilityContext context) {
        context.level().addFreshEntity(CraneEntity.create(context));
    }
}
