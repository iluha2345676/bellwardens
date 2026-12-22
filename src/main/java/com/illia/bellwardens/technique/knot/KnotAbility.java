package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.world.entity.player.Player;

/** Основа здібностей Вузлярського ладу: їх підсилюють мотузки, які вже напнуто. */
abstract class KnotAbility extends Ability {
    KnotAbility(int slot, Gesture gesture) {
        super(Attunement.KNOT, slot, gesture);
    }

    @Override
    public float powerFactor(Player player) {
        return Tension.power(player);
    }
}
