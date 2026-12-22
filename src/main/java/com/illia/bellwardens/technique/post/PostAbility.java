package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.world.entity.player.Player;

/** Основа здібностей Поштового ладу: що більше адресатів поруч, то дешевша кожна наступна відправка. */
abstract class PostAbility extends Ability {
    private static final float DISCOUNT = 0.08f;
    private static final int MAX_DISCOUNTED = 4;

    PostAbility(int slot, Gesture gesture) {
        super(Attunement.POST, slot, gesture);
    }

    @Override
    public float costFactor(Player player) {
        return 1 - DISCOUNT * Math.min(MAX_DISCOUNTED, Stamps.count(player));
    }
}
