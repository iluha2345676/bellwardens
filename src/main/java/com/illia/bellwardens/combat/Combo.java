package com.illia.bellwardens.combat;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.network.ComboPayload;
import com.illia.bellwardens.network.StrikePayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Комбо: рахує повні удари поспіль і виконує завершальний удар правою кнопкою. */
public final class Combo {
    /** Скільки тіків ланцюжок чекає наступного удару. Сокира теж встигає замахнутися. */
    public static final int TIMEOUT = 36;
    private static final double REACH = 4.5;

    private Combo() {}

    /** Легкий удар повним замахом влучив у ціль. */
    static void onHit(ServerPlayer player, LivingEntity target) {
        CombatState state = CombatState.get(player);
        long now = player.level().getGameTime();
        state.comboHits = now <= state.comboUntil ? Math.min(state.comboHits + 1, Finisher.GREAT_TOLL.hits) : 1;
        state.comboUntil = now + TIMEOUT;
        StrikePayload.send(player, Strike.light(state.comboHits));
        PacketDistributor.sendToPlayer(player, new ComboPayload(state.comboHits, false));
    }

    /** Права кнопка після двох і більше ударів. Повертає true, якщо завершальний удар відбувся. */
    public static boolean finish(ServerPlayer player) {
        CombatState state = CombatState.get(player);
        Finisher finisher = player.level().getGameTime() <= state.comboUntil ? Finisher.forHits(state.comboHits) : null;
        if (finisher == null || !player.isAlive() || player.isSpectator() || WardenData.get(player).casting() != null) {
            return false;
        }
        if (!ResonanceManager.spend(player, finisher.cost)) {
            player.displayClientMessage(ResonanceManager.lacking(WardenData.get(player)), true);
            return false;
        }
        reset(state);
        PacketDistributor.sendToPlayer(player, new ComboPayload(finisher.hits, true));
        StrikePayload.send(player, finisher.strike);
        player.level().playSound(null, player.blockPosition(), finisher.sound.get(), SoundSource.PLAYERS, 1, 1);
        player.resetAttackStrengthTicker();

        LivingEntity target = lookedAt(player);
        List<LivingEntity> victims = switch (finisher) {
            case SWING -> target == null ? List.of() : List.of(target);
            case ROUND -> Targets.foesAround(player, player.position(), finisher.radius, 2);
            case GREAT_TOLL -> Targets.foesAround(player, target == null ? inFront(player) : target.position(), finisher.radius, 2);
        };
        LivingEntity main = target != null && victims.contains(target) ? target : victims.isEmpty() ? null : victims.getFirst();
        for (LivingEntity victim : victims) {
            strike(player, victim, finisher, victim == main);
        }
        if (finisher.radius > 0) {
            Vec3 center = finisher == Finisher.ROUND || main == null ? player.position() : main.position();
            RingOptions.send(player.serverLevel(), center, RingOptions.PATINA, finisher.radius);
        }
        if (main != null) {
            ItemStack weapon = player.getMainHandItem();
            if (weapon.isDamageableItem()) {
                weapon.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            }
        }
        return true;
    }

    private static void strike(ServerPlayer player, LivingEntity victim, Finisher finisher, boolean main) {
        DamageSource source = player.damageSources().playerAttack(player);
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * finisher.power
                * ServerConfig.DAMAGE_MULTIPLIER.get().floatValue();
        damage = EnchantmentHelper.modifyDamage(player.serverLevel(), player.getMainHandItem(), victim, source, damage);
        // Завершення йде одразу за легким ударом, тож звичайний захист після поранення його не гасить.
        victim.invulnerableTime = 0;
        if (!victim.hurt(source, damage)) {
            return;
        }
        Vec3 away = victim.position().subtract(player.position()).multiply(1, 0, 1).normalize();
        switch (finisher) {
            case SWING -> Targets.push(victim, away.scale(1.1).add(0, 0.35, 0));
            case ROUND -> Targets.push(victim, away.scale(0.6).add(0, 0.25, 0));
            case GREAT_TOLL -> victim.addEffect(new MobEffectInstance(ModEffects.STAGGER, 30, 0, false, true, true), player);
        }
        HitStop.apply(victim, 3);
        if (main) {
            OnBeatStrike.ring(player, victim, damage);
        }
    }

    static void reset(CombatState state) {
        state.comboHits = 0;
        state.comboUntil = 0;
    }

    /** Ворог перед гравцем у межах удару: найближчий до лінії погляду. */
    private static LivingEntity lookedAt(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        LivingEntity best = null;
        double bestDot = 0.6;
        for (LivingEntity target : Targets.enemiesAround(player, player.position(), REACH, 3)) {
            double dot = target.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (dot > bestDot && player.hasLineOfSight(target)) {
                best = target;
                bestDot = dot;
            }
        }
        return best;
    }

    private static Vec3 inFront(ServerPlayer player) {
        return player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
    }
}
