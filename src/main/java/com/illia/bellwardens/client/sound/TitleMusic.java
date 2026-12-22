package com.illia.bellwardens.client.sound;

import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Музика меню: плавно з'являється поза світом і плавно стихає після входу у світ. */
public final class TitleMusic {
    private static final float FADE_PER_TICK = 1 / 50f;
    private static final int RETRY_TICKS = 40;

    private static Track track;
    private static int retry;

    private TitleMusic() {}

    /** Чи має зараз грати музика моду замість стандартної. */
    public static boolean isWanted() {
        return ClientConfig.TITLE_MUSIC.get() && Minecraft.getInstance().level == null;
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        boolean wanted = isWanted();
        if (track != null) {
            track.rising = wanted;
        }
        if (!wanted || minecraft.getOverlay() != null || --retry > 0) {
            return;
        }
        if (track == null || track.isStopped() || !minecraft.getSoundManager().isActive(track)) {
            track = new Track();
            minecraft.getSoundManager().play(track);
        }
        retry = RETRY_TICKS;
    }

    private static final class Track extends AbstractTickableSoundInstance {
        private boolean rising = true;

        private Track() {
            super(ModSounds.TITLE_MUSIC.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0;
        }

        @Override
        public void tick() {
            volume = Mth.clamp(volume + (rising ? FADE_PER_TICK : -FADE_PER_TICK), 0, 1);
            if (!rising && volume <= 0) {
                stop();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
