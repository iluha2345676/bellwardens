package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.WoolBallEntity;

/** Клубок: сувій вовни влучає у ворога, обмотує його й глушить. Заглушений забуває, за ким гнався. */
public final class WoolBallAbility extends VoicelessAbility {
    public WoolBallAbility(int slot) {
        super(slot, Gesture.BUNDLE);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(WoolBallEntity.create(context));
    }
}
