package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.world.entity.player.Player;

/** Основа здібностей Іржавого ладу: зібраний брухт заміняє частину відгону. */
abstract class RustAbility extends Ability {
    RustAbility(int slot, Gesture gesture) {
        super(Attunement.RUST, slot, gesture);
    }

    @Override
    public float costFactor(Player player) {
        return Scrap.costFactor(player);
    }

    @Override
    public final void cast(AbilityContext context) {
        Scrap.spend(context.player());
        build(context);
    }

    /** Складає споруду з брухту. */
    protected abstract void build(AbilityContext context);
}
