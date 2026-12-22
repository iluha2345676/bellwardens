package com.illia.bellwardens.client.boss;

import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Музика боса: плавно з'являється на початку бою, гучнішає з кожним розділом і стихає після перемоги. */
public final class BossMusic {
    private static final float FADE = 1 / 40f;
    private static Track track;

    private BossMusic() {}

    public static boolean isWanted() {
        GreatPromise boss = ClientBoss.nearest();
        return boss != null && !boss.isDeadOrDying();
    }

    static void tick(Minecraft minecraft) {
        if (!isWanted()) {
            return;
        }
        PromiseKind kind = ClientBoss.nearest().kind();
        if (track == null || track.kind != kind || track.isStopped() || !minecraft.getSoundManager().isActive(track)) {
            minecraft.getMusicManager().stopPlaying();
            track = new Track(kind);
            minecraft.getSoundManager().play(track);
        }
    }

    private static final class Track extends AbstractTickableSoundInstance {
        private final PromiseKind kind;

        private Track(PromiseKind kind) {
            super(ModSounds.BOSS_MUSIC.get(kind).get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.kind = kind;
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.01f;
        }

        @Override
        public void tick() {
            GreatPromise boss = ClientBoss.nearest();
            boolean wanted = this == track && isWanted() && boss.kind() == kind;
            float goal = wanted ? 0.55f + 0.15f * boss.chapter() : 0;
            volume += Mth.clamp(goal - volume, -FADE, FADE);
            if (!wanted && volume <= 0) {
                stop();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
