package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.NookEntity;

/** Глухий кут: коло з ватяних ковдр, у якому падають снаряди й гаснуть вибухи. */
public final class NookAbility extends VoicelessAbility {
    public NookAbility(int slot) {
        super(slot, Gesture.DRAPE);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(NookEntity.create(context));
    }
}
