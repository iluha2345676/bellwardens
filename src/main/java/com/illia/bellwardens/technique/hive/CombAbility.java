package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Стільник: гравця й друзів поруч укривають воскові чарунки. Кожна спиняє один удар і лікує медом. */
public final class CombAbility extends HiveAbility {
    private static final int CELLS = 3;

    public CombAbility(int slot) {
        super(slot, Gesture.SMEAR);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        for (LivingEntity friend : context.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(context.stats().radius()),
                entity -> entity.isAlive() && Targets.isFriend(player, entity))) {
            friend.addEffect(new MobEffectInstance(ModEffects.WAXED, context.stats().duration(), CELLS - 1, false, false, true), player);
            context.level().sendParticles(ModParticles.WAX.get(), friend.getX(), friend.getY() + 1, friend.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
        }
        context.level().playSound(null, player.blockPosition(), ModSounds.HIVE_WAX.get(), SoundSource.PLAYERS, 1, 1);
    }
}
