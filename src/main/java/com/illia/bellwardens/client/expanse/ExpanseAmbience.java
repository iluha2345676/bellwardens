package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.technique.Attunement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Тло обширу: кожен простір звучить по-своєму, а після зіткнення одне тло плавно переходить в інше. */
final class ExpanseAmbience extends AbstractTickableSoundInstance {
    private static final float FADE = 1 / 30f;
    private static ExpanseAmbience current;

    private final Attunement attunement;

    private ExpanseAmbience(Attunement attunement) {
        super(ExpanseView.of(attunement).ambience(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.attunement = attunement;
        looping = true;
        delay = 0;
        relative = true;
        attenuation = Attenuation.NONE;
        volume = 0;
    }

    static void update(Minecraft minecraft) {
        Attunement wanted = ClientExpanse.attunement();
        if (wanted != null && (current == null || current.isStopped() || current.attunement != wanted)) {
            current = new ExpanseAmbience(wanted);
            minecraft.getSoundManager().play(current);
        }
    }

    @Override
    public void tick() {
        boolean wanted = this == current && ClientExpanse.attunement() == attunement;
        volume = Mth.clamp(volume + (wanted ? FADE : -FADE), 0, 1);
        if (!wanted && volume <= 0) {
            stop();
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
