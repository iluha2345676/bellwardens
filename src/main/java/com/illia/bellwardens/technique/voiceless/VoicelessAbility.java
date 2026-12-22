package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;

/** Основа прийомів Безголосого: вони живляться зібраною тишею, а не відгоном. */
abstract class VoicelessAbility extends Ability {
    VoicelessAbility(int slot, Gesture gesture) {
        super(Attunement.VOICELESS, slot, gesture);
    }
}
