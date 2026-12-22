package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.Hazards;
import com.illia.bellwardens.expanse.BossArena;
import com.illia.bellwardens.expanse.BossArenas;
import com.illia.bellwardens.expanse.StationTerrain;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Стрілочник. Обіцяв, що потяг прийде вчасно. В обширі колії гудуть перед потягом, а важіль може перевести його просто на самого Стрілочника. */
public final class SwitchmanEntity extends GreatPromise {
    /** Відстань колій від середини станції по осі Z. */
    public static final int[] TRACKS = {-16, -8, 0, 8, 16};
    public static final float TRACK_HALF = 2.2f;
    public static final int TIMETABLE = 170;
    /** Стільки тіків колія гуде, перш ніж з'явиться потяг. */
    public static final int NOTICE = 66;
    public static final int RUN = 30;
    public static final float TRAIN_START = -55;
    public static final float TRAIN_SPEED = 5;
    public static final float TRAIN_LENGTH = 38;
    private static final double SIGNAL_REACH = 7.5;

    private final Set<UUID> struck = new HashSet<>();
    private Vec3 heading = Vec3.ZERO;
    private ServerPlayer switcher;

    public SwitchmanEntity(EntityType<? extends GreatPromise> type, Level level) {
        super(type, level, PromiseKind.SWITCHMAN);
    }

    @Override
    protected List<Move> createMoves() {
        return List.of(new Signal(), new Handcar(), new Trolley());
    }

    /** Крило семафора падає на той бік, на якому його піднято. Gauge: 1 ліве, -1 праве. */
    private final class Signal extends Move {
        private Signal() {
            super("signal", 24, 14, 50);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < SIGNAL_REACH;
        }

        @Override
        protected void prepare(LivingEntity target, int tick) {
            if (tick == 1) {
                setGauge(side(target) >= 0 ? 1 : -1);
            }
        }

        @Override
        protected void release(LivingEntity target) {
            playSound(ModSounds.BOSS_SWEEP.get(), 2, 0.8f);
            for (LivingEntity foe : foes(position(), SIGNAL_REACH, 4)) {
                if (side(foe) * gauge() > -0.3 && strike(foe, 1.3)) {
                    Hazards.shove(foe, position(), 0.9, 0.35);
                }
            }
        }

        /** Додатне число, якщо ціль ліворуч від боса. */
        private double side(LivingEntity target) {
            Vec3 left = Vec3.directionFromRotation(0, yBodyRot - 90);
            return target.position().subtract(position()).normalize().dot(left);
        }

        @Override
        protected void end() {
            setGauge(0);
        }
    }

    /** Дрезина: два ривки поспіль, другий із новим прицілом. */
    private final class Handcar extends Move {
        private Handcar() {
            super("handcar", 22, 52, 70);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return onGround() && distanceTo(target) > 4 && distanceTo(target) < 22;
        }

        private void aim(LivingEntity target) {
            heading = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            struck.clear();
            hazards.lane(position(), heading, 16, 1.2f, 0, 9, ModParticles.LINT.get());
        }

        @Override
        protected void prepare(LivingEntity target, int tick) {
            if (tick == 13) {
                aim(target);
                playSound(ModSounds.BOSS_WHISTLE.get(), 1.4f, 1.4f);
            }
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick == 25 && target != null) {
                aim(target);
            }
            if (tick <= 18 || tick > 34) {
                setDeltaMovement(heading.x * 0.9, Math.min(0, getDeltaMovement().y), heading.z * 0.9);
                turnTo((float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90, 180);
                for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4), SwitchmanEntity.this::isFoe)) {
                    if (struck.add(foe.getUUID()) && strike(foe, 1.1)) {
                        Targets.push(foe, heading.scale(0.8).add(0, 0.4, 0));
                    }
                }
            }
        }
    }

    /** Кличе порожній вагон просто крізь ціль. */
    private final class Trolley extends Move {
        private Trolley() {
            super("trolley", 20, 30, 80);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 24;
        }

        @Override
        protected void release(LivingEntity target) {
            int count = chapter() == 1 ? 1 : 2;
            for (int i = 0; i < count; i++) {
                float angle = random.nextFloat() * Mth.PI + i * Mth.HALF_PI;
                Vec3 way = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
                hazards.lane(target.position().subtract(way.scale(11)), way, 22, 1.5f, 1.2f, 34,
                        new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState()));
            }
            playSound(ModSounds.BOSS_WHISTLE.get(), 2, 1);
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick == 28) {
                playSound(ModSounds.BOSS_TRAIN.get(), 1.5f, 1.4f);
            }
        }
    }

    /** Семафор показує, яке саме крило зараз упаде. */
    @Override
    protected String gesture() {
        return move().equals("signal") ? gauge() >= 0 ? "signal_left" : "signal_right" : move();
    }

    // --- Розклад ---

    /** Де зараз передок потяга відносно середини станції, за тіком розкладу. */
    public static float trainFront(float time) {
        return TRAIN_START + (time - NOTICE) * TRAIN_SPEED;
    }

    @Override
    public void arenaTick(BossArena arena) {
        int time = arena.age() % TIMETABLE;
        if (time == 0) {
            struck.clear();
            switcher = null;
            int first = nearestTrack(arena, getTarget());
            int tracks = 1 << first;
            if (chapter() >= 3) {
                tracks |= 1 << (first + 1 + random.nextInt(TRACKS.length - 1)) % TRACKS.length;
            }
            arena.setData(tracks);
            arena.play(ModSounds.BOSS_WHISTLE.get(), 0.8f);
        } else if (time == NOTICE - 10) {
            arena.play(ModSounds.BOSS_TRAIN.get(), 1);
        } else if (time >= NOTICE && time < NOTICE + RUN) {
            runTrain(arena, trainFront(time));
        } else if (time == NOTICE + RUN) {
            arena.setData(0);
        }
    }

    private int nearestTrack(BossArena arena, LivingEntity target) {
        if (target == null) {
            return random.nextInt(TRACKS.length);
        }
        double z = target.getZ() - arena.centerVec().z;
        int best = 0;
        for (int i = 1; i < TRACKS.length; i++) {
            if (Math.abs(TRACKS[i] - z) < Math.abs(TRACKS[best] - z)) {
                best = i;
            }
        }
        return best;
    }

    private void runTrain(BossArena arena, float front) {
        Vec3 center = arena.centerVec();
        List<LivingEntity> bodies = new ArrayList<>(foes(center, 28, 10));
        bodies.add(this);
        for (int i = 0; i < TRACKS.length; i++) {
            if ((arena.data() & 1 << i) == 0) {
                continue;
            }
            for (LivingEntity body : bodies) {
                double x = body.getX() - center.x;
                double z = body.getZ() - center.z - TRACKS[i];
                boolean hit = Math.abs(z) < TRACK_HALF + body.getBbWidth() / 4 && x < front && x > front - TRAIN_LENGTH && body.getY() < center.y + 5;
                if (!hit || !struck.add(body.getUUID())) {
                    continue;
                }
                if (body == this) {
                    if (!isBusy()) {
                        // Власний потяг збиває його з ніг і завдає помітної шкоди.
                        hurt(switcher == null ? damageSources().generic() : damageSources().playerAttack(switcher), getMaxHealth() * 0.05f);
                        stun(100);
                    }
                } else if (strikeByExpanse(body, 2)) {
                    Targets.push(body, new Vec3(0.6, 0.5, z >= 0 ? 1.1 : -1.1));
                }
            }
        }
    }

    /** Важіль переводить потяг на свою колію, поки той ще не прийшов. */
    @Override
    public boolean onUse(BossArena arena, ServerPlayer player, BlockPos pos) {
        if (!level().getBlockState(pos).is(Blocks.LEVER)) {
            return false;
        }
        int track = StationTerrain.trackOf(pos.subtract(arena.center()));
        int time = arena.age() % TIMETABLE;
        if (track < 0 || arena.data() == 0 || time >= NOTICE - 4) {
            player.displayClientMessage(Component.translatable("boss.bellwardens.switchman.late"), true);
            return true;
        }
        arena.setData(1 << track);
        switcher = player;
        arena.play(ModSounds.BOSS_SWITCH.get(), 1);
        return true;
    }

    @Override
    public Component hint() {
        return sign() > 0 ? Component.translatable("boss.bellwardens.switchman.train") : super.hint();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        BossArena arena = BossArenas.at(this);
        setSign(arena != null && arena.data() != 0 && arena.age() % TIMETABLE < NOTICE ? 1 : 0);
    }
}
