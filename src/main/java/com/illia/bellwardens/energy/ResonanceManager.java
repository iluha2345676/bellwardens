package com.illia.bellwardens.energy;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.Rank;
import com.illia.bellwardens.data.SkillNode;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.item.WardenArmorItem;
import com.illia.bellwardens.network.ModNetwork;
import com.illia.bellwardens.network.RankUpPayload;
import com.illia.bellwardens.registry.ModArmorMaterials;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.shard.ShardGifts;
import com.illia.bellwardens.technique.voiceless.Silence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.network.PacketDistributor;

/** Серверна логіка відгону: витрати, відновлення, виснаження й досвід. */
public final class ResonanceManager {
    private ResonanceManager() {}

    /**
     * Витрачає відгін з урахуванням контролю. Повертає false і нічого не списує,
     * якщо гравець виснажений або запасу замало.
     */
    public static boolean spend(ServerPlayer player, float baseCost) {
        WardenData data = WardenData.get(player);
        float cost = baseCost * (1 - data.control());
        if (data.isExhausted() || data.energy() < cost) {
            return false;
        }
        data.setEnergy(data.energy() - cost);
        if (cost > 0 && data.energy() <= 0 && !data.isVoiceless()) {
            exhaust(player);
        }
        return true;
    }

    /** Чого саме бракує: відгону чи тиші. */
    public static Component lacking(WardenData data) {
        return Component.translatable(data.isVoiceless() ? "message.bellwardens.no_silence" : "message.bellwardens.no_energy");
    }

    /** Спорожнює шкалу й вмикає виснаження. */
    public static void exhaust(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        data.setEnergy(0);
        BodyReinforcement.stop(player);
        int ticks = Math.round(ServerConfig.EXHAUSTION_SECONDS.get() * 20
                * (1 + data.bonus(SkillNode.Bonus.EXHAUSTION)));
        data.setExhaustedTicks(ticks);
        if (ticks > 0) {
            player.addEffect(new MobEffectInstance(ModEffects.EXHAUSTION, ticks, 0, false, false, true));
            player.displayClientMessage(Component.translatable("message.bellwardens.exhausted"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE,
                    SoundSource.PLAYERS, 0.7f, 0.5f);
        }
    }

    /** Знімає виснаження достроково. */
    public static void clearExhaustion(ServerPlayer player) {
        WardenData.get(player).setExhaustedTicks(0);
        player.removeEffect(ModEffects.EXHAUSTION);
    }

    public static void tick(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.isExhausted()) {
            data.setExhaustedTicks(data.exhaustedTicks() - 1);
        }
        if (data.isVoiceless()) {
            Silence.tick(player, data);
            return;
        }
        if (data.isReinforcing() || data.energy() >= data.maxEnergy()) {
            return;
        }
        float regen = data.regenPerSecond() / 20f * ShardGifts.regen(player);
        if (WardenArmorItem.worn(player, ModArmorMaterials.RINGER) >= 2) {
            regen *= 1.1f;
        }
        if (data.isMeditating()) {
            regen *= ServerConfig.MEDITATION_REGEN.get().floatValue()
                    * (1 + data.bonus(SkillNode.Bonus.MEDITATION_REGEN));
        }
        if (data.isExhausted()) {
            regen *= 0.5f;
        }
        data.setEnergy(data.energy() + regen);
    }

    /** Нараховує досвід, повідомляє про новий рівень і ранг. */
    public static void giveXp(ServerPlayer player, int baseAmount) {
        WardenData data = WardenData.get(player);
        Rank before = data.rank();
        int amount = (int) Math.round(baseAmount * ServerConfig.XP_MULTIPLIER.get()
                * (1 + data.bonus(SkillNode.Bonus.XP)) * ShardGifts.xp(player) * (Trinkets.has(player, ModItems.CHALK_STUB) ? 1.15 : 1));
        if (data.addXp(amount) == 0) {
            return;
        }
        player.displayClientMessage(Component.translatable("message.bellwardens.level_up", data.level()), true);
        player.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8f, 1.4f);
        // Аура росте з рівнем, тож про нього мають знати всі поруч.
        ModNetwork.broadcastAura(player);
        if (data.rank() != before) {
            PacketDistributor.sendToPlayer(player, new RankUpPayload(data.rank()));
        }
    }
}
