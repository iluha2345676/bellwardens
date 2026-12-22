package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;

/** Переадресація: частина кожного удару потрапляє в конверт і летить до когось із адресатів. */
public final class ForwardingAbility extends PostAbility {
    private static final int COLOR = 0x86A4D6;

    public ForwardingAbility(int slot) {
        super(slot, Gesture.SEAL);
    }

    @Override
    public void cast(AbilityContext context) {
        context.player().addEffect(new MobEffectInstance(ModEffects.FORWARDING, context.stats().duration(), 0, false, false, true));
        RingOptions.send(context.level(), context.player().position(), COLOR, 3);
        context.level().playSound(null, context.player().blockPosition(), ModSounds.POST_STAMP.get(), SoundSource.PLAYERS, 1, 0.8f);
    }
}
