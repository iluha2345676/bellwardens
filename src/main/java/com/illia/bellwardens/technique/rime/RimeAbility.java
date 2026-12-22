package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.world.entity.player.Player;

/** Основа здібностей Інеєвого ладу: сила росте разом із візерунком на землі. */
abstract class RimeAbility extends Ability {
    RimeAbility(int slot, Gesture gesture) {
        super(Attunement.RIME, slot, gesture);
    }

    @Override
    public float powerFactor(Player player) {
        return Frost.power(player);
    }
}
