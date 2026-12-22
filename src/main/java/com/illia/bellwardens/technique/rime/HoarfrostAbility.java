package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;

/** Паморозь: зброя вкривається інеєм, студить ворогів, а кожен крок лишає на землі частину візерунка. */
public final class HoarfrostAbility extends RimeAbility {
    public HoarfrostAbility(int slot) {
        super(slot, Gesture.EXHALE);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        player.addEffect(new MobEffectInstance(ModEffects.HOARFROST, context.stats().duration(), 0, false, false, true));
        Frost.draw(player, player.position(), player.getYRot());
        context.level().sendParticles(ModParticles.FLAKE.get(), player.getX(), player.getY() + 1, player.getZ(), 24, 0.4, 0.6, 0.4, 0.04);
        context.level().playSound(null, player.blockPosition(), ModSounds.RIME_HOAR.get(), SoundSource.PLAYERS, 1, 1);
    }
}
