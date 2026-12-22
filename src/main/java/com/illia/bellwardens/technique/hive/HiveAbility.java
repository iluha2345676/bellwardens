package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.world.entity.player.Player;

/** Основа здібностей Пасічницького ладу: що більший рій, то вони сильніші. */
abstract class HiveAbility extends Ability {
    HiveAbility(int slot, Gesture gesture) {
        super(Attunement.HIVE, slot, gesture);
    }

    @Override
    public float powerFactor(Player player) {
        return Swarm.power(player);
    }
}
