package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Глиняна сорочка: м'який шар на тілі гасить удари й липне до того, хто б'є. Біля печі вона твердіє. */
public final class ClayCoatAbility extends ClayAbility {
    public ClayCoatAbility(int slot) {
        super(slot, Gesture.KNEAD);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        int duration = context.stats().duration();
        player.addEffect(new MobEffectInstance(ModEffects.CLAY_COAT, duration, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 1, false, false, true));
        ClayWork.splash(context.level(), player.position().add(0, 1, 0), 26);
        context.level().playSound(null, player.blockPosition(), ModSounds.CLAY_KNEAD.get(), SoundSource.PLAYERS, 1, 1);
    }

    /** Жар печі обпалює сорочку: вона вдвічі міцніша. */
    public static void harden(ServerPlayer player) {
        MobEffectInstance coat = player.getEffect(ModEffects.CLAY_COAT);
        if (coat != null && coat.getAmplifier() == 0) {
            player.addEffect(new MobEffectInstance(ModEffects.CLAY_COAT, coat.getDuration(), 1, false, false, true));
            player.level().playSound(null, player.blockPosition(), ModSounds.CLAY_BAKE.get(), SoundSource.PLAYERS, 1, 1.2f);
        }
    }
}
