package com.illia.bellwardens.ability;

import com.illia.bellwardens.combat.Guard;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.network.CastPayload;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.shard.ShardGifts;
import com.illia.bellwardens.vow.Vow;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Єдине місце, де здібності запускаються: перевіряє умови, списує відгін, веде жест і перезарядку. */
public final class AbilityExecutor {
    private AbilityExecutor() {}

    /** Починає здібність із колеса. Повертає true, якщо вона почалася. */
    public static boolean tryCast(ServerPlayer player, int slot) {
        WardenData data = WardenData.get(player);
        if (!player.isAlive() || player.isSpectator() || data.casting() != null
                || ExpanseManager.isCharging(player)) {
            return false;
        }
        if (data.attunement() == null) {
            return refuse(player, Component.translatable("message.bellwardens.no_attunement"));
        }
        Ability ability = ModAbilities.find(data.attunement(), slot);
        if (ability == null) {
            return false;
        }
        if (data.burnout() > 0) {
            return refuse(player, Component.translatable("message.bellwardens.burnout", (data.burnout() + 19) / 20));
        }
        if (player.hasEffect(ModEffects.MUFFLED)) {
            return refuse(player, Component.translatable("message.bellwardens.muffled"));
        }
        int cooldown = data.cooldown(ability.id());
        if (cooldown > 0) {
            return refuse(player, Component.translatable("message.bellwardens.cooldown",
                    ability.displayName(), (cooldown + 19) / 20));
        }
        AbilityStats stats = ability.stats();
        if (!ResonanceManager.spend(player, stats.cost() * ability.costFactor(player) * ShardGifts.cost(player))) {
            return refuse(player, ResonanceManager.lacking(data));
        }
        Meditation.stop(player);
        SecondBreath.stop(player);
        Guard.end(player);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new CastPayload(player.getId(), ability.gesture(), stats.castTime()));
        data.startCasting(ability, stats.castTime());
        if (stats.castTime() == 0) {
            release(player, data);
        }
        return true;
    }

    public static void tick(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        data.tickCooldowns();
        if (data.casting() != null && data.tickCasting()) {
            release(player, data);
        }
    }

    private static void release(ServerPlayer player, WardenData data) {
        Ability ability = data.casting();
        data.stopCasting();
        if (player.isSpectator()) {
            return;
        }
        AbilityStats stats = ability.stats();
        data.setCooldown(ability.id(), Math.round(stats.cooldown() * ability.cooldownFactor(player)
                * (1 - data.vows().boon(Vow.TREE)) * ShardGifts.cooldown(player)));
        ability.cast(new AbilityContext(player, player.serverLevel(), stats, ability.powerFactor(player)));
    }

    private static boolean refuse(ServerPlayer player, Component reason) {
        player.displayClientMessage(reason, true);
        return false;
    }
}
