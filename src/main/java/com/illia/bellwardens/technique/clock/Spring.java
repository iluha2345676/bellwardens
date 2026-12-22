package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

/** Завід: біг і влучання накручують пружину годинникаря, а наступний механізм забирає всі її витки й працює довше. */
public final class Spring {
    public static final int MAX = 4;
    private static final int KEEP_TICKS = 300;
    /** Наскільки один виток подовжує роботу механізму. */
    private static final float PER_COIL = 0.2f;

    private Spring() {}

    /** Скільки витків накручено. Ефект бачить і клієнт. */
    public static int coils(Player player) {
        MobEffectInstance wound = player.getEffect(ModEffects.WOUND);
        return wound == null ? 0 : wound.getAmplifier() + 1;
    }

    public static void wind(ServerPlayer player) {
        int coils = Math.min(MAX, coils(player) + 1);
        player.addEffect(new MobEffectInstance(ModEffects.WOUND, KEEP_TICKS, coils - 1, false, false, true));
        player.playNotifySound(ModSounds.CLOCK_WIND.get(), SoundSource.PLAYERS, 0.35f, 0.9f + coils * 0.12f);
    }

    /** Віддає всі витки. */
    static int release(ServerPlayer player) {
        int coils = coils(player);
        player.removeEffect(ModEffects.WOUND);
        return coils;
    }

    static int stretch(int ticks, int coils) {
        return Math.round(ticks * (1 + PER_COIL * coils));
    }
}
