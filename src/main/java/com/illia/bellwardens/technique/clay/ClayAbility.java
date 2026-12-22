package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

/** Основа здібностей Гончарного ладу: на землі, глині й череп'ї вони дешевші, бо матеріал уже під ногами. */
public abstract class ClayAbility extends Ability {
    public static final TagKey<Block> POTTERS_GROUND = TagKey.create(Registries.BLOCK, Bellwardens.id("potters_ground"));
    private static final float DISCOUNT = 0.75f;

    ClayAbility(int slot, Gesture gesture) {
        super(Attunement.CLAY, slot, gesture);
    }

    public static boolean standsOnClay(Player player) {
        return player.level().getBlockState(player.getOnPos()).is(POTTERS_GROUND)
                || player.level().getBlockState(player.blockPosition().below()).is(POTTERS_GROUND);
    }

    @Override
    public float costFactor(Player player) {
        return standsOnClay(player) ? DISCOUNT : 1;
    }
}
