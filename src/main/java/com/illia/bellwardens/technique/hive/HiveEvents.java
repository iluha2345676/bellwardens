package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.projectile.BeeEntity;
import com.illia.bellwardens.entity.projectile.SwarmEntity;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Рій живе поруч із пасічником: з'являється разом із ладом, мститься тим, хто б'є, а воскові чарунки спиняють удари. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class HiveEvents {
    /** Більше за це одна чарунка не втримає. */
    private static final float CELL_LIMIT = 7;
    private static final float HONEY = 2;
    private static final float GUARD_STING = 2;
    private static final int CHECK_INTERVAL = 20;

    private HiveEvents() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % CHECK_INTERVAL == 0 && player.isAlive()
                && !player.isSpectator() && WardenData.get(player).attunement() == Attunement.HIVE && Swarm.of(player) == null) {
            player.level().addFreshEntity(SwarmEntity.create(player));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || event.getAmount() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        MobEffectInstance wax = victim.getEffect(ModEffects.WAXED);
        if (wax != null) {
            breakCell(victim, wax);
            event.setAmount(Math.max(0, event.getAmount() - CELL_LIMIT));
        }
        if (victim instanceof ServerPlayer player && event.getSource().getEntity() instanceof LivingEntity attacker
                && event.getSource().getDirectEntity() == attacker && Targets.canHurt(player, attacker)
                && WardenData.get(player).attunement() == Attunement.HIVE && Swarm.send(player, 1) == 1) {
            Vec3 way = attacker.position().subtract(player.position()).normalize().add(0, 0.4, 0);
            player.level().addFreshEntity(BeeEntity.sting(player, player.position().add(0, 1.2, 0), way, attacker, GUARD_STING));
        }
    }

    private static void breakCell(LivingEntity victim, MobEffectInstance wax) {
        victim.removeEffect(ModEffects.WAXED);
        if (wax.getAmplifier() > 0) {
            victim.addEffect(new MobEffectInstance(ModEffects.WAXED, wax.getDuration(), wax.getAmplifier() - 1, false, false, true));
        }
        victim.heal(HONEY);
        ((ServerLevel) victim.level()).sendParticles(ModParticles.WAX.get(), victim.getX(), victim.getY() + 1, victim.getZ(), 16, 0.3, 0.4, 0.3, 0.15);
        victim.level().playSound(null, victim.blockPosition(), ModSounds.HIVE_CELL.get(), SoundSource.PLAYERS, 1, 1);
    }
}
