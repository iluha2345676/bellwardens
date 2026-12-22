package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.FootstepsEntity;

/** Чужі кроки: сліди без господаря біжать уперед, і вороги женуться за їхнім звуком. */
public final class FootstepsAbility extends VoicelessAbility {
    public FootstepsAbility(int slot) {
        super(slot, Gesture.TIPTOE);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(FootstepsEntity.create(context));
    }
}
