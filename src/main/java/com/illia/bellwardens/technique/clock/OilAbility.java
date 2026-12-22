package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Мастило: змащує суглоби гравцеві й друзям, а механізмам поруч додає ходу. */
public final class OilAbility extends ClockAbility {
    private static final int EXTRA_RUN = 80;
    private static final int COLOR = 0xE8B64A;

    public OilAbility(int slot) {
        super(slot, Gesture.OIL);
    }

    @Override
    protected void start(AbilityContext context, int coils) {
        ServerPlayer player = context.player();
        ServerLevel level = context.level();
        float radius = context.stats().radius();
        int duration = Spring.stretch(context.stats().duration(), coils);
        for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                entity -> entity.isAlive() && Targets.isFriend(player, entity))) {
            friend.addEffect(new MobEffectInstance(ModEffects.OILED, duration, 0, false, false, true), player);
            level.sendParticles(ModParticles.COG.get(), friend.getX(), friend.getY() + 0.8, friend.getZ(), 14, 0.35, 0.5, 0.35, 0.08);
        }
        ClockWork.rewindAll(player, player.position(), radius * 2, EXTRA_RUN);
        RingOptions.send(level, player.position(), COLOR, radius);
        level.playSound(null, player.blockPosition(), ModSounds.CLOCK_OIL.get(), SoundSource.PLAYERS, 1, 1);
    }
}
