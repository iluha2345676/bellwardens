package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;

/** Основа здібностей Годинникового ладу: кожна забирає накручені витки пружини. */
abstract class ClockAbility extends Ability {
    ClockAbility(int slot, Gesture gesture) {
        super(Attunement.CLOCK, slot, gesture);
    }

    @Override
    public final void cast(AbilityContext context) {
        start(context, Spring.release(context.player()));
    }

    /** Запускає механізм. Coils показує, скільки витків йому дісталося. */
    protected abstract void start(AbilityContext context, int coils);
}
