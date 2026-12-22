package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.network.ArenaStatePayload;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Вигляд п'яти обширів босів. Небо кожного малює expanse_sky, номери від 9 до 13. */
final class ArenaView implements ExpanseView {
    private static final Map<PromiseKind, ArenaView> ALL = new EnumMap<>(PromiseKind.class);

    static {
        for (PromiseKind kind : PromiseKind.values()) {
            ALL.put(kind, new ArenaView(kind));
        }
    }

    private final PromiseKind kind;

    private ArenaView(PromiseKind kind) {
        this.kind = kind;
    }

    static ArenaView of(PromiseKind kind) {
        return ALL.get(kind);
    }

    @Override
    public int kind() {
        return 9 + kind.ordinal();
    }

    @Override
    public float mood(float age) {
        return ClientArena.tension(0);
    }

    @Override
    public Fog fog(float mood) {
        float dim = 1 - 0.35f * mood;
        return switch (kind) {
            case FIELD_WATCH -> new Fog(0.52f * dim, 0.31f * dim, 0.16f * dim, 22, 62);
            case FAIR -> new Fog(0.17f * dim, 0.10f * dim, 0.24f * dim, 28, 80);
            case CLASSROOM -> new Fog(0.10f * dim, 0.17f * dim, 0.15f * dim, 26, 74);
            case SWITCHMAN -> new Fog(0.15f + 0.05f * mood, 0.12f * dim, 0.11f * dim, 26, 80);
            case SILENT -> new Fog(0.20f * dim, 0.23f * dim, 0.30f * dim, 18, 60);
        };
    }

    /** Підказки боса показує його власна смуга. */
    @Override
    public Hint hint(float age, boolean own) {
        return null;
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.BOSS_MUSIC.get(kind).get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (random.nextInt(4) != 0) {
            return;
        }
        SimpleParticleType particle = switch (kind) {
            case FIELD_WATCH -> ModParticles.POLLEN.get();
            case FAIR -> ModParticles.PAPER.get();
            case CLASSROOM -> ModParticles.LINT.get();
            case SWITCHMAN -> ModParticles.EMBER.get();
            case SILENT -> ModParticles.FLAKE.get();
        };
        level.addParticle(particle, spot.x, spot.y + 4, spot.z, random.nextGaussian() * 0.02, -0.01, random.nextGaussian() * 0.02);
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        ArenaStatePayload state = ClientArena.state();
        if (kind == PromiseKind.SWITCHMAN && state.data() != 0) {
            Trains.render(event, center, state.data(), age);
        }
    }
}
