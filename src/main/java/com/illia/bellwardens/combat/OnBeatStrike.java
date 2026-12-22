package com.illia.bellwardens.combat;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.network.BeatPayload;
import com.illia.bellwardens.network.StrikePayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Удар у такт. Повний удар розгойдує в цілі язик невидимого дзвона. Якщо натиснути F, коли язик торкається
 * стінки, ціль дзвенить: дістає ще один удар і повертає відгін. Влучання поспіль складаються в передзвін,
 * дзвін гойдається швидше, а звук перекидається на сусідніх ворогів. П'яте влучання завершує передзвін.
 */
public final class OnBeatStrike {
    public static final int FULL_PEAL = 5;
    /** Скільки тіків передзвін чекає на наступне влучання. */
    private static final int PEAL_TIMEOUT = 120;
    private static final int SLOWEST_CONTACT = 9;
    private static final float ENERGY_BACK = 4;
    /** Найбільша затримка мережі, яку сервер вибачає, у тіках. */
    private static final int MAX_LAG = 8;

    private OnBeatStrike() {}

    /** Розгойдує дзвін у цілі. */
    static void ring(ServerPlayer player, LivingEntity target, float damage) {
        CombatState state = CombatState.get(player);
        long now = player.level().getGameTime();
        if (now > state.pealUntil) {
            state.peal = 0;
        }
        state.beatStart = now;
        state.beatContact = SLOWEST_CONTACT - state.peal;
        state.beatTarget = target.getId();
        state.beatDamage = damage;
        send(player, BeatPayload.Kind.SWING, state);
    }

    public static void press(ServerPlayer player) {
        CombatState state = CombatState.get(player);
        if (!state.isBeatRinging()) {
            return;
        }
        int lag = Mth.clamp(player.connection.latency() / 50, 0, MAX_LAG);
        long age = player.level().getGameTime() - state.beatStart - lag;
        // Один тік запасу з обох боків: клієнт і сервер рахують тіки не одночасно.
        boolean inTime = age >= state.beatContact - 2 && age <= state.beatContact - 1 + ServerConfig.BEAT_WINDOW.get();
        state.beatStart = -1;
        if (inTime && player.isAlive() && player.level().getEntity(state.beatTarget) instanceof LivingEntity target
                && Targets.canHurt(player, target) && target.distanceToSqr(player) < 144) {
            hit(player, target, state);
        } else {
            miss(player, state);
        }
    }

    private static void hit(ServerPlayer player, LivingEntity target, CombatState state) {
        ServerLevel level = player.serverLevel();
        WardenData data = WardenData.get(player);
        state.peal++;
        state.pealUntil = level.getGameTime() + PEAL_TIMEOUT;
        boolean full = state.peal >= FULL_PEAL;
        float damage = (2 + state.beatDamage * 0.5f) * (1 + 0.15f * (state.peal - 1)) * (0.75f + 0.25f * data.output())
                * ServerConfig.BEAT_DAMAGE.get().floatValue() * ServerConfig.DAMAGE_MULTIPLIER.get().floatValue();
        if (!data.isExhausted()) {
            data.setEnergy(data.energy() + ENERGY_BACK * (Trinkets.has(player, ModItems.CLAPPER_PENDANT) ? 2 : 1));
        }
        strike(player, target, damage, state.peal);
        // Звук перескакує далі: що довший передзвін, то більше ворогів його чують.
        int echoes = full ? Integer.MAX_VALUE : state.peal - 1;
        double radius = full ? 6 : 4;
        for (LivingEntity other : Targets.foesAround(player, target.position(), radius, 3)) {
            if (other != target && echoes-- > 0) {
                strike(player, other, damage * 0.5f, state.peal);
            }
        }
        StrikePayload.send(player, Strike.BEAT);
        level.playSound(null, target.blockPosition(), ModSounds.BEAT_HIT.get(), SoundSource.PLAYERS, 1.2f,
                0.8f + 0.12f * state.peal);
        if (full) {
            RingOptions.send(level, target.position(), RingOptions.AMBER, 6);
            level.playSound(null, target.blockPosition(), ModSounds.BEAT_FULL.get(), SoundSource.PLAYERS, 1.4f, 1);
        }
        send(player, full ? BeatPayload.Kind.FULL : BeatPayload.Kind.HIT, state);
        if (full) {
            state.peal = 0;
        }
    }

    private static void strike(ServerPlayer player, LivingEntity target, float damage, int peal) {
        target.invulnerableTime = 0;
        if (!Targets.hurt(player, Targets.PEAL, player, target, damage)) {
            return;
        }
        HitStop.apply(target, 2);
        ServerLevel level = player.serverLevel();
        Vec3 middle = target.getBoundingBox().getCenter();
        level.sendParticles(ModParticles.NOTCH.get(), middle.x, middle.y, middle.z, 5 + 3 * peal,
                target.getBbWidth() * 0.25, target.getBbHeight() * 0.2, target.getBbWidth() * 0.25, 0.28);
        RingOptions.send(level, new Vec3(target.getX(), middle.y, target.getZ()), RingOptions.AMBER, 1.2f + 0.3f * peal);
    }

    private static void miss(ServerPlayer player, CombatState state) {
        state.peal = 0;
        player.level().playSound(null, player.blockPosition(), ModSounds.BEAT_MISS.get(), SoundSource.PLAYERS, 0.7f, 1);
        send(player, BeatPayload.Kind.MISS, state);
    }

    /** Язик, якого ніхто не зупинив, заспокоюється сам. */
    static void tick(ServerPlayer player, CombatState state) {
        long now = player.level().getGameTime();
        if (state.beatStart >= 0 && now - state.beatStart > SLOWEST_CONTACT + ServerConfig.BEAT_WINDOW.get() + MAX_LAG) {
            state.beatStart = -1;
        }
        if (state.peal > 0 && now > state.pealUntil) {
            state.peal = 0;
        }
    }

    private static void send(ServerPlayer player, BeatPayload.Kind kind, CombatState state) {
        PacketDistributor.sendToPlayer(player, new BeatPayload(kind, state.beatContact, ServerConfig.BEAT_WINDOW.get(), state.peal));
    }
}
