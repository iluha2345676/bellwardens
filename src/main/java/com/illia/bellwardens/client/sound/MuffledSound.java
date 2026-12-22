package com.illia.bellwardens.client.sound;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

/** Звук, почутий крізь вовну: тихіший і трохи нижчий. Усе інше бере від справжнього. */
record MuffledSound(SoundInstance origin, float share) implements SoundInstance {
    @Override
    public ResourceLocation getLocation() {
        return origin.getLocation();
    }

    @Override
    public WeighedSoundEvents resolve(SoundManager manager) {
        return origin.resolve(manager);
    }

    @Override
    public Sound getSound() {
        return origin.getSound();
    }

    @Override
    public SoundSource getSource() {
        return origin.getSource();
    }

    @Override
    public boolean isLooping() {
        return origin.isLooping();
    }

    @Override
    public boolean isRelative() {
        return origin.isRelative();
    }

    @Override
    public int getDelay() {
        return origin.getDelay();
    }

    @Override
    public float getVolume() {
        return origin.getVolume() * share;
    }

    @Override
    public float getPitch() {
        return origin.getPitch() * (0.8f + 0.2f * share);
    }

    @Override
    public double getX() {
        return origin.getX();
    }

    @Override
    public double getY() {
        return origin.getY();
    }

    @Override
    public double getZ() {
        return origin.getZ();
    }

    @Override
    public Attenuation getAttenuation() {
        return origin.getAttenuation();
    }
}
