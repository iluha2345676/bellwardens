package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.GreatHushEntity;

/** Велика тиша: кілька секунд удари не лунають, а тоді весь проковтнутий гуркіт повертається водночас. */
public final class GreatHushAbility extends VoicelessAbility {
    public GreatHushAbility(int slot) {
        super(slot, Gesture.MUTE);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(GreatHushEntity.create(context));
    }
}
