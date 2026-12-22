package com.illia.bellwardens.combat;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.network.DamageNumberPayload;
import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Зв'язує бойові механіки з подіями гри: удар, отримана шкода, снаряд, тік. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class CombatEvents {
    private CombatEvents() {}

    /** Запам'ятовує ціль повного замаху, щоб потім відрізнити її від зачеплених помахом меча. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            CombatState.get(player).swingTarget = player.getAttackStrengthScale(0.5f) > 0.9f ? event.getTarget().getId() : -1;
            Guard.end(player);
            SecondBreath.stop(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof Mob attacker && attacker == source.getDirectEntity() 
                && (attacker.hasEffect(ModEffects.STAGGER) || attacker.hasEffect(ModEffects.BAKED))) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (event.getAmount() <= 0) {
            return;
        }
        if (Dodge.avoids(player, source)) {
            event.setCanceled(true);
            return;
        }
        float left = Guard.absorb(player, source, event.getAmount());
        if (left <= 0) {
            event.setCanceled(true);
        } else {
            event.setAmount(left);
        }
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer hurt && event.getNewDamage() > 0) {
            SecondBreath.interrupt(hurt);
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || player == victim || player instanceof FakePlayer
                || event.getNewDamage() <= 0) {
            return;
        }
        DamageNumberPayload.Kind kind = source.is(Targets.PEAL) ? DamageNumberPayload.Kind.BEAT
                : Targets.isAbility(source) ? DamageNumberPayload.Kind.ABILITY : DamageNumberPayload.Kind.PLAIN;
        PacketDistributor.sendToPlayer(player, new DamageNumberPayload(victim.getId(), event.getNewDamage(), kind));

        CombatState state = CombatState.get(player);
        if (source.is(DamageTypes.PLAYER_ATTACK) && state.swingTarget == victim.getId()) {
            state.swingTarget = -1;
            Combo.onHit(player, victim);
            OnBeatStrike.ring(player, victim, event.getNewDamage());
        }
    }

    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer player
                && Guard.reflect(player, event.getProjectile())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.isAlive()) {
            CombatState state = CombatState.get(player);
            OnBeatStrike.tick(player, state);
            Guard.tick(player, state);
            SecondBreath.tick(player);
        }
    }
}
