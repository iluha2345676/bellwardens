package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.expanse.BossArena;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Мовчальник. Дзвіниця, якій доручили задзвонити, коли прийде біда, і яка змовчала. В обширі її замок відчиняють дзвони, якщо повторити мелодію. */
public final class SilentEntity extends GreatPromise {
    public static final int BELLS = 4;
    public static final double BELL_DISTANCE = 15;
    private static final float LOCKED = 0.25f;
    private static final float[] NOTES = {0.75f, 0.94f, 1.12f, 1.5f};
    private static final int SHOW_PACE = 18;
    private static final int LISTEN_TICKS = 260;
    private static final int OPEN_TICKS = 200;
    private static final int SILENCE_WARNING = 90;
    private static final double SHELTER = 5;

    /** Стан мелодії. Sign показує клієнтові: 0 тихо, 1 дзвони грають, 2 черга гравця, 3 відімкнено, 4 насувається тиша. */
    private static final int REST = 0;
    private static final int SHOW = 1;
    private static final int LISTEN = 2;
    private static final int OPEN = 3;
    private static final int SILENCE = 4;

    private final List<Integer> melody = new ArrayList<>();
    private int heard;
    private int clock;
    private int shelter;
    private int songs;

    public SilentEntity(EntityType<? extends GreatPromise> type, Level level) {
        super(type, level, PromiseKind.SILENT);
    }

    @Override
    protected List<Move> createMoves() {
        return List.of(new Stomp(), new Lash(), new Hush(), new Shingles());
    }

    /** Важкі стовпи б'ють у землю: дві хвилі, між ними треба стрибнути двічі. */
    private final class Stomp extends Move {
        private Stomp() {
            super("stomp", 26, 30, 60);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 12;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick == 1 || tick == 15) {
                hazards.wave(position(), 13, 0.9f);
                playSound(ModSounds.BOSS_STOMP.get(), 2.5f, tick == 1 ? 0.7f : 0.8f);
            }
            if (tick == 1) {
                for (LivingEntity foe : foes(position(), 3.4, 2)) {
                    strike(foe, 1);
                }
            }
        }
    }

    /** Обірвана мотузка описує коло над самою землею. */
    private final class Lash extends Move {
        private static final int TURN = 36;
        private final Map<UUID, Integer> lashed = new HashMap<>();
        private float from;

        private Lash() {
            super("lash", 24, TURN * 2, 70);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 11;
        }

        @Override
        protected void release(LivingEntity target) {
            lashed.clear();
            Vec3 way = target.position().subtract(position());
            from = (float) Math.atan2(way.z, way.x) - Mth.HALF_PI;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            float angle = from + Mth.TWO_PI * tick / TURN;
            setGauge(angle);
            if (tick % 12 == 1) {
                playSound(ModSounds.BOSS_SWEEP.get(), 1.8f, 0.7f);
            }
            Vec3 rope = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
            for (LivingEntity foe : foes(position(), 11, 2)) {
                Vec3 way = foe.position().subtract(position()).multiply(1, 0, 1);
                double along = way.dot(rope);
                double aside = way.subtract(rope.scale(along)).length();
                boolean low = foe.getY() < getY() + 0.6;
                if (along > 0 && aside < 0.9 && low && tick - lashed.getOrDefault(foe.getUUID(), -99) > 16) {
                    lashed.put(foe.getUUID(), tick);
                    if (strike(foe, 0.9)) {
                        Targets.push(foe, rope.yRot(-1.57f).scale(0.8).add(0, 0.35, 0));
                    }
                }
            }
        }
    }

    /** Тиша розходиться колом: хто лишився в ньому, той кілька секунд не може кликати здібностей. */
    private final class Hush extends Move {
        private Hush() {
            super("hush", 34, 10, 90);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 8;
        }

        @Override
        protected void prepare(LivingEntity target, int tick) {
            if (tick % 8 == 1) {
                RingOptions.send((ServerLevel) level(), position(), 0x3A4660, 8);
            }
        }

        @Override
        protected void release(LivingEntity target) {
            playSound(ModSounds.BOSS_HUSH.get(), 2, 1);
            for (LivingEntity foe : foes(position(), 8, 5)) {
                strike(foe, 0.6);
                foe.addEffect(new MobEffectInstance(ModEffects.MUFFLED, 90, 0, false, true, true), SilentEntity.this);
            }
        }
    }

    /** З даху сиплеться гонта. */
    private final class Shingles extends Move {
        private Shingles() {
            super("shingles", 20, 50, 70);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) > 5;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick % 7 != 1) {
                return;
            }
            for (LivingEntity foe : foes(position(), 26, 10)) {
                Vec3 at = foe.position().add(random.nextGaussian(), 0, random.nextGaussian());
                hazards.mark(at, 1.8f, 0.8f, 24, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_PLANKS.defaultBlockState()), null);
            }
        }
    }

    // --- Замок і мелодія ---

    @Override
    public boolean isTense() {
        return sign() == SILENCE;
    }

    public boolean isLocked() {
        return chapter() >= 2 && sign() != OPEN && !isStunned();
    }

    @Override
    protected float vulnerability() {
        return isLocked() ? LOCKED : super.vulnerability();
    }

    /** Де стоїть дзвін із таким номером: північ, схід, південь, захід. */
    public static Vec3 bell(BossArena arena, int index) {
        float angle = Mth.HALF_PI * index - Mth.HALF_PI;
        return arena.centerVec().add(Mth.cos(angle) * BELL_DISTANCE, 1, Mth.sin(angle) * BELL_DISTANCE);
    }

    private void change(int state) {
        setSign(state);
        clock = 0;
    }

    @Override
    public void arenaTick(BossArena arena) {
        clock++;
        switch (sign()) {
            case SHOW -> {
                if (clock % SHOW_PACE == 0) {
                    int step = clock / SHOW_PACE - 1;
                    if (step < melody.size()) {
                        toll(arena, melody.get(step), RingOptions.AMBER);
                    } else {
                        change(LISTEN);
                    }
                }
            }
            case LISTEN -> {
                if (clock > LISTEN_TICKS) {
                    change(REST);
                }
            }
            case OPEN -> {
                if (clock > OPEN_TICKS) {
                    playSound(ModSounds.BOSS_SWITCH.get(), 2, 0.6f);
                    change(REST);
                }
            }
            case SILENCE -> tickSilence(arena);
            default -> {
                if (clock > 60 && !isBusy()) {
                    if (chapter() >= 3 && songs % 2 == 1) {
                        shelter = random.nextInt(BELLS);
                        songs++;
                        arena.play(ModSounds.BOSS_HUSH.get(), 0.7f);
                        change(SILENCE);
                    } else {
                        compose();
                        change(SHOW);
                    }
                }
            }
        }
    }

    /** Мелодія, яку треба повторити. */
    public List<Integer> melody() {
        return List.copyOf(melody);
    }

    private void compose() {
        songs++;
        heard = 0;
        melody.clear();
        for (int i = 0; i < chapter() + 1; i++) {
            int next;
            do {
                next = random.nextInt(BELLS);
            } while (!melody.isEmpty() && melody.getLast() == next);
            melody.add(next);
        }
    }

    private void toll(BossArena arena, int bell, int color) {
        Vec3 at = bell(arena, bell);
        RingOptions.send((ServerLevel) level(), at, color, 5);
        particles(ModParticles.NOTCH.get(), at.add(0, 2, 0), 24, 0.5, 0.1);
        arena.play(ModSounds.BOSS_NOTE.get(), NOTES[bell]);
    }

    /** Гравець ударив у дзвін. */
    @Override
    public boolean onUse(BossArena arena, ServerPlayer player, BlockPos pos) {
        if (!level().getBlockState(pos).is(Blocks.BELL)) {
            return false;
        }
        int bell = 0;
        for (int i = 1; i < BELLS; i++) {
            if (bell(arena, i).distanceToSqr(Vec3.atCenterOf(pos)) < bell(arena, bell).distanceToSqr(Vec3.atCenterOf(pos))) {
                bell = i;
            }
        }
        if (sign() != LISTEN) {
            return true;
        }
        if (melody.get(heard) != bell) {
            toll(arena, bell, 0xC8553A);
            hazards.wave(position(), 20, 0.9f);
            change(REST);
        } else {
            toll(arena, bell, RingOptions.PATINA);
            if (++heard == melody.size()) {
                change(OPEN);
                stun(70);
            }
        }
        return true;
    }

    /** Велика тиша накриває все, крім кола біля дзвона, що досі бринить. */
    private void tickSilence(BossArena arena) {
        Vec3 safe = bell(arena, shelter);
        if (clock % 8 == 0) {
            RingOptions.send((ServerLevel) level(), safe, RingOptions.AMBER, (float) SHELTER);
        }
        if (clock % 30 == 1) {
            arena.play(ModSounds.BOSS_NOTE.get(), NOTES[shelter]);
        }
        if (clock < SILENCE_WARNING) {
            return;
        }
        arena.play(ModSounds.BOSS_HUSH.get(), 1);
        RingOptions.send((ServerLevel) level(), arena.centerVec().add(0, 1, 0), 0x3A4660, 24);
        for (LivingEntity foe : foes(arena.centerVec(), 28, 12)) {
            if (foe.position().subtract(safe).horizontalDistance() > SHELTER + 0.4 && strikeByExpanse(foe, 2)) {
                foe.addEffect(new MobEffectInstance(ModEffects.MUFFLED, 100, 0, false, true, true), this);
            }
        }
        change(REST);
    }

    @Override
    public Component hint() {
        return switch (sign()) {
            case SHOW -> Component.translatable("boss.bellwardens.silent.show");
            case LISTEN -> Component.translatable("boss.bellwardens.silent.repeat");
            case OPEN -> Component.translatable("boss.bellwardens.silent.open");
            case SILENCE -> Component.translatable("boss.bellwardens.silent.silence");
            default -> isLocked() ? Component.translatable("boss.bellwardens.silent.locked") : super.hint();
        };
    }
}
