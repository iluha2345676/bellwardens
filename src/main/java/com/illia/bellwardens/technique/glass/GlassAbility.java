package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.world.entity.player.Player;

/** Основа здібностей Склярського ладу: що світліше навколо, то вони сильніші. */
abstract class GlassAbility extends Ability {
    GlassAbility(int slot, Gesture gesture) {
        super(Attunement.GLASS, slot, gesture);
    }

    @Override
    public float powerFactor(Player player) {
        return LightSense.power(player);
    }
}
