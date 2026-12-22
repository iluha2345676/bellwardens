package com.illia.bellwardens.energy;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.combat.CombatState;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.Rank;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.network.BreathPayload;
import com.illia.bellwardens.network.CastPayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Друге дихання. Його чує той, хто переміг кількох ворогів, поки власний відгін мовчав. Гравець робить до трьох
 * повільних подихів: на кожному видиху лікується. Другий видих знімає шкідливі ефекти, третій скорочує мовчання ладу.
 */
public final class SecondBreath {
    public static final int BREATH_TICKS = 40;
    private static final ResourceLocation COOLDOWN = Bellwardens.id("second_breath");
    private static final int COOLDOWN_TICKS = 300;
    private static final float BREATH_COST = 12;
    /** На скільки тіків третій видих скорочує мовчання ладу. */
    private static final int BURNOUT_RELIEF = 400;

    private SecondBreath() {}

    /** Скільки подихів доступно: ранг Учня дає один, Вістовий робить два, Дзвонар усі три. */
    public static int breaths(Rank rank) {
        return Math.min(3, rank.ordinal() + 1);
    }

    public static void toggle(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.breathTicks() > 0) {
            finish(player, data);
        } else if (!data.hasSecondBreath()) {
            say(player, Component.translatable("message.bellwardens.breath_locked", data.silentKills(), ServerConfig.BREATH_KILLS.get()));
        } else if (data.cooldown(COOLDOWN) > 0) {
            say(player, Component.translatable("message.bellwardens.breath_cooldown", (data.cooldown(COOLDOWN) + 19) / 20));
        } else if (player.isAlive() && !player.isSpectator() && data.casting() == null && !ExpanseManager.isCharging(player)
                && !CombatState.get(player).isGuarding()) {
            if (data.isExhausted() || !ResonanceManager.spend(player, BREATH_COST)) {
                say(player, ResonanceManager.lacking(data));
                return;
            }
            Meditation.stop(player);
            begin(player, data, 1);
        }
    }

    private static void begin(ServerPlayer player, WardenData data, int index) {
        data.setBreath(1, index);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new CastPayload(player.getId(), Gesture.BREATHE, BREATH_TICKS));
        PacketDistributor.sendToPlayer(player, new BreathPayload(index, breaths(data.rank())));
        player.level().playSound(null, player.blockPosition(), ModSounds.BREATH_IN.get(), SoundSource.PLAYERS, 0.8f, 1);
    }

    public static void tick(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.breathTicks() == 0) {
            return;
        }
        int index = data.breathIndex();
        if (data.breathTicks() < BREATH_TICKS) {
            data.setBreath(data.breathTicks() + 1, index);
            return;
        }
        exhale(player, data, index);
        if (index < breaths(data.rank()) && ResonanceManager.spend(player, BREATH_COST)) {
            begin(player, data, index + 1);
        } else {
            finish(player, data);
        }
    }

    private static void exhale(ServerPlayer player, WardenData data, int index) {
        player.heal((3 + 2 * data.output()) * ServerConfig.BREATH_HEALING.get().floatValue());
        if (index == 2) {
            for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    player.removeEffect(effect.getEffect());
                }
            }
        } else if (index == 3 && data.burnout() > 0) {
            data.relieveBurnout(BURNOUT_RELIEF);
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.BREATH_OUT.get(), SoundSource.PLAYERS, 0.9f, 0.9f + 0.1f * index);
        RingOptions.send(player.serverLevel(), player.position().add(0, 0.9, 0), 0xDDF3E4, 1 + 0.5f * index);
    }

    /** Поранення збиває подих. Уже зроблені видихи лишаються. */
    public static void interrupt(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.breathTicks() > 0) {
            finish(player, data);
            say(player, Component.translatable("message.bellwardens.breath_broken"));
        }
    }

    /** Гравець сам почав іншу дію. */
    public static void stop(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.breathTicks() > 0) {
            finish(player, data);
        }
    }

    private static void finish(ServerPlayer player, WardenData data) {
        data.setBreath(0, 0);
        data.setCooldown(COOLDOWN, COOLDOWN_TICKS);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new CastPayload(player.getId(), Gesture.BREATHE, CastPayload.CANCEL));
        PacketDistributor.sendToPlayer(player, new BreathPayload(0, 0));
    }

    /** Ворог загинув від руки гравця. Рахується, лише поки відгін або лад мовчить. */
    public static void onKill(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.hasSecondBreath() || !data.isExhausted() && data.burnout() == 0) {
            return;
        }
        int needed = ServerConfig.BREATH_KILLS.get();
        if (data.addSilentKill() >= needed) {
            awaken(player);
        } else {
            say(player, Component.translatable("message.bellwardens.breath_progress", data.silentKills(), needed));
        }
    }

    public static void awaken(ServerPlayer player) {
        WardenData.get(player).setSecondBreath(true);
        say(player, Component.translatable("message.bellwardens.breath_awakened"));
        player.playNotifySound(ModSounds.BREATH_AWAKEN.get(), SoundSource.PLAYERS, 1, 1);
        RingOptions.send(player.serverLevel(), player.position(), 0xDDF3E4, 5);
    }

    private static void say(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
