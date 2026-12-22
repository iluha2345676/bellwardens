package com.illia.bellwardens.client.zone;

import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Тло тиші: ледь чутний гул у вухах, який стає гучнішим, що глибше зайти. */
final class ZoneAmbience extends AbstractTickableSoundInstance {
    private static ZoneAmbience current;

    private ZoneAmbience() {
        super(ModSounds.ZONE_AMBIENT.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        looping = true;
        delay = 0;
        relative = true;
        attenuation = Attenuation.NONE;
        volume = 0;
    }

    static void update(Minecraft minecraft) {
        if (ClientZone.isInside() && (current == null || current.isStopped())) {
            current = new ZoneAmbience();
            minecraft.getSoundManager().play(current);
        }
    }

    @Override
    public void tick() {
        volume = Mth.lerp(0.06f, volume, ClientZone.depth());
        if (volume < 0.01f && !ClientZone.isInside()) {
            stop();
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
