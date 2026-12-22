package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.world.entity.player.Player;

/** Основа здібностей Припливного ладу: приплив додає сили, відплив зменшує витрати. */
abstract class TideAbility extends Ability {
    private static final float SHIFT = 0.25f;

    TideAbility(int slot, Gesture gesture) {
        super(Attunement.TIDE, slot, gesture);
    }

    @Override
    public float powerFactor(Player player) {
        return TideCycle.isHigh(player.level()) ? 1 + SHIFT : 1;
    }

    @Override
    public float costFactor(Player player) {
        return TideCycle.isLow(player.level()) ? 1 - SHIFT : 1;
    }

    @Override
    public float cooldownFactor(Player player) {
        return TideCycle.isLow(player.level()) ? 1 - SHIFT : 1;
    }
}
