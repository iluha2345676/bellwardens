package com.illia.bellwardens.combat;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.network.StrikePayload;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/** Ривок убік. Перші тіки гравця не зачепити, а на місці лишаються його відлуння. */
public final class Dodge {
    private static final int SAFE_TICKS = 6;
    private static final int COOLDOWN = 16;
    private static final double SPEED = 0.95;

    private Dodge() {}

    /** Напрямок відносно погляду: вперед і ліворуч, кожен від -1 до 1. */
    public static boolean tryDodge(ServerPlayer player, int forward, int left) {
        CombatState state = CombatState.get(player);
        long now = player.level().getGameTime();
        if (forward == 0 && left == 0 || now < state.nextDodge || !player.isAlive() || player.isSpectator()
                || !player.onGround() || player.isPassenger() || player.isInWater() || ExpanseManager.isCharging(player)
                || WardenData.get(player).casting() != null) {
            return false;
        }
        if (!ResonanceManager.spend(player, ServerConfig.DODGE_COST.get().floatValue() * (Trinkets.has(player, ModItems.FAIR_TICKET) ? 0.5f : 1))) {
            player.displayClientMessage(ResonanceManager.lacking(WardenData.get(player)), true);
            return false;
        }
        Guard.end(player);
        Meditation.stop(player);
        SecondBreath.stop(player);
        state.dodgeUntil = now + SAFE_TICKS;
        state.nextDodge = now + COOLDOWN;
        Vec3 direction = new Vec3(left, 0, forward).normalize().yRot((float) Math.toRadians(-player.getYRot()));
        Targets.push(player, direction.scale(SPEED).add(0, 0.16, 0));
        StrikePayload.send(player, Strike.DODGE);
        player.level().playSound(null, player.blockPosition(), ModSounds.DODGE.get(), SoundSource.PLAYERS, 0.8f, 1);
        return true;
    }

    /** Ривок рятує від ударів і снарядів, але не від падіння, вогню чи гарантованого удару обширу. */
    static boolean avoids(ServerPlayer player, DamageSource source) {
        return player.level().getGameTime() < CombatState.get(player).dodgeUntil && source.getSourcePosition() != null;
    }
}
