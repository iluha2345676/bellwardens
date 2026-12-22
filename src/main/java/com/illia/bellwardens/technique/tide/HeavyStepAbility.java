package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.AbilityStats;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Важкий крок: тіло стає важким, як якір. Його не зрушити з місця, а кожне падіння б'є хвилею. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class HeavyStepAbility extends TideAbility {
    private static final float MIN_FALL = 1.5f;
    private static final float MAX_COUNTED_FALL = 20;

    public HeavyStepAbility(int slot) {
        super(slot, Gesture.STOMP);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        player.addEffect(new MobEffectInstance(ModEffects.HEAVY_STEP, context.stats().duration(), 0, false, false, true));
        RingOptions.send(context.level(), player.position(), RingOptions.PATINA, 2);
        context.level().playSound(null, player.blockPosition(), ModSounds.TIDE_SLAM.get(), SoundSource.PLAYERS, 0.5f, 1.3f);
    }

    /** Падіння не шкодить гравцеві, а шкода ворогам росте з висотою. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasEffect(ModEffects.HEAVY_STEP)) {
            return;
        }
        event.setCanceled(true);
        if (event.getDistance() < MIN_FALL) {
            return;
        }
        ServerLevel level = player.serverLevel();
        HeavyStepAbility ability = ModAbilities.HEAVY_STEP.get();
        AbilityStats stats = ability.stats();
        AbilityContext context = new AbilityContext(player, level, stats, ability.powerFactor(player));
        float fall = Math.min(event.getDistance(), MAX_COUNTED_FALL);
        float radius = context.radius() * (0.7f + fall / MAX_COUNTED_FALL);
        for (LivingEntity target : Targets.enemiesAround(player, player.position(), radius, 2)) {
            Targets.hurt(player, player, target, context.damage() * (1 + fall * 0.15f));
            Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            Targets.push(target, away.scale(0.6).add(0, 0.4, 0));
        }
        RingOptions.send(level, player.position(), RingOptions.AMBER, radius);
        level.sendParticles(ModParticles.FOAM.get(), player.getX(), player.getY() + 0.2, player.getZ(),
                (int) (20 + fall * 3), radius * 0.4, 0.1, radius * 0.4, 0.25);
        level.playSound(null, player.blockPosition(), ModSounds.TIDE_SLAM.get(), SoundSource.PLAYERS, 1, 0.9f);
    }
}
