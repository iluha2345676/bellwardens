package com.illia.bellwardens.combat;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.network.ModNetwork;
import com.illia.bellwardens.network.StrikePayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Блок зброєю або руками. У перші тіки він відбиває удар повністю, приголомшує нападника й розгойдує в ньому дзвін. */
public final class Guard {
    /** Частка шкоди, яку звичайний блок пропускає. */
    private static final float LEAK = 0.4f;
    private static final int PARRY_COOLDOWN = 12;
    private static final int STAGGER_TICKS = 30;

    private Guard() {}

    public static void begin(ServerPlayer player) {
        CombatState state = CombatState.get(player);
        WardenData data = WardenData.get(player);
        if (state.isGuarding() || !player.isAlive() || player.isSpectator() || player.isUsingItem()
                || data.casting() != null || data.isExhausted() || ExpanseManager.isCharging(player)) {
            return;
        }
        long now = player.level().getGameTime();
        Meditation.stop(player);
        SecondBreath.stop(player);
        state.guardStart = now;
        // Часті натискання не дають вічного парирування.
        state.canParry = now >= state.nextParry;
        state.nextParry = now + PARRY_COOLDOWN;
        ModNetwork.broadcastAura(player);
    }

    public static void end(ServerPlayer player) {
        CombatState state = CombatState.get(player);
        if (state.isGuarding()) {
            state.guardStart = -1;
            ModNetwork.broadcastAura(player);
        }
    }

    static void tick(ServerPlayer player, CombatState state) {
        if (state.isGuarding() && (player.isUsingItem() || player.isSpectator() || WardenData.get(player).casting() != null)) {
            end(player);
        }
    }

    /** Скільки шкоди лишиться після блоку. Нуль означає парирування. */
    static float absorb(ServerPlayer player, DamageSource source, float amount) {
        CombatState state = CombatState.get(player);
        if (!state.isGuarding() || player.invulnerableTime > 10 || source.is(DamageTypeTags.BYPASSES_SHIELD) || !faces(player, source.getSourcePosition())) {
            return amount;
        }
        if (isParrying(player, state)) {
            parried(player);
            // Ворог, що тисне впритул, не вдарить іще раз тієї ж миті.
            state.dodgeUntil = player.level().getGameTime() + 6;
            if (source.getEntity() instanceof LivingEntity attacker && attacker == source.getDirectEntity()) {
                attacker.addEffect(new MobEffectInstance(ModEffects.STAGGER, STAGGER_TICKS, 0, false, true, true), player);
                HitStop.apply(attacker, 3);
                OnBeatStrike.ring(player, attacker, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
            return 0;
        }
        float stopped = amount * (1 - LEAK);
        if (!ResonanceManager.spend(player, stopped)) {
            end(player);
            // Відгону не вистачило: блок розбито, парирувати можна буде не одразу.
            state.nextParry = player.level().getGameTime() + 40;
            sound(player, ModSounds.GUARD_BREAK.get(), 1);
            return amount;
        }
        sound(player, ModSounds.GUARD.get(), 0.9f + player.getRandom().nextFloat() * 0.2f);
        return amount * LEAK;
    }

    /** Відбиває снаряд туди, куди дивиться гравець. */
    static boolean reflect(ServerPlayer player, Projectile projectile) {
        CombatState state = CombatState.get(player);
        if (!state.isGuarding() || !isParrying(player, state) || !faces(player, projectile.position())) {
            return false;
        }
        parried(player);
        projectile.setOwner(player);
        projectile.setDeltaMovement(player.getLookAngle().scale(Math.max(1, projectile.getDeltaMovement().length())));
        projectile.hasImpulse = true;
        projectile.hurtMarked = true;
        return true;
    }

    private static boolean isParrying(ServerPlayer player, CombatState state) {
        return state.canParry && player.level().getGameTime() - state.guardStart <= ServerConfig.PARRY_WINDOW.get() + (Trinkets.has(player, ModItems.SIGNAL_LENS) ? 2 : 0);
    }

    private static void parried(ServerPlayer player) {
        StrikePayload.send(player, Strike.PARRY);
        sound(player, ModSounds.PARRY.get(), 1);
        Vec3 front = player.position().add(player.getLookAngle().multiply(0.8, 0, 0.8)).add(0, 1, 0);
        RingOptions.send(player.serverLevel(), front, RingOptions.PATINA, 1.4f);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1, pitch);
    }

    /** Блок закриває 140 градусів перед гравцем. */
    private static boolean faces(ServerPlayer player, Vec3 from) {
        if (from == null) {
            return false;
        }
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 to = from.subtract(player.position()).multiply(1, 0, 1);
        return to.lengthSqr() < 1.0E-4 || to.normalize().dot(look) > 0.34;
    }
}
