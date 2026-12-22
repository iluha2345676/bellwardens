package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.entity.Hazards;
import com.illia.bellwardens.entity.unheard.UnheardShot;
import com.illia.bellwardens.expanse.BossArena;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Польовий Сторож. Громада обіцяла змінити його вранці. Він світить ліхтарем, і хто потрапить у світло, на того летить вороння. Ховає висока трава. */
public final class FieldWatchEntity extends GreatPromise {
    public static final double SIGHT = 17;
    /** Половина кута, під яким видно світло ліхтаря. */
    public static final float CONE = 24 * Mth.DEG_TO_RAD;
    private static final int NOTICE = 16;
    private static final int ROUND = 220;
    private static final int ROUND_LIGHT = 80;
    private static final double VAULT = 14;

    private final Map<UUID, Integer> noticed = new HashMap<>();

    public FieldWatchEntity(EntityType<? extends GreatPromise> type, Level level) {
        super(type, level, PromiseKind.FIELD_WATCH);
    }

    @Override
    protected List<Move> createMoves() {
        return List.of(new Rattle(), new Reap(), new Vault());
    }

    /** Калатало: три звуки, три кола по землі. */
    private final class Rattle extends Move {
        private Rattle() {
            super("rattle", 22, 34, 70);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 13;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick % 11 == 1) {
                hazards.wave(position(), 12, 0.8f);
                playSound(ModSounds.BOSS_RATTLE.get(), 2, 0.9f + tick * 0.008f);
            }
        }
    }

    /** Порожні рукави замітають коло на висоті голови: треба присісти. */
    private final class Reap extends Move {
        private Reap() {
            super("reap", 24, 30, 70);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 6;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick % 10 != 1) {
                return;
            }
            playSound(ModSounds.BOSS_SWEEP.get(), 1.6f, 0.9f);
            for (LivingEntity foe : foes(position(), 6.5, 4)) {
                if (foe.getBoundingBox().maxY > getY() + 1.55 && strike(foe, 0.9)) {
                    Hazards.shove(foe, position(), 0.8, 0.3);
                }
            }
        }
    }

    /** Перестрибує на своїй жердині туди, де ціль стояла на початку замаху. */
    private final class Vault extends Move {
        private Vec3 landing = Vec3.ZERO;

        private Vault() {
            super("vault", 26, 26, 80);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return onGround() && distanceTo(target) > 5 && distanceTo(target) < VAULT;
        }

        @Override
        protected void prepare(LivingEntity target, int tick) {
            if (tick == 8) {
                landing = target.position();
                hazards.mark(landing, 3.6f, 1.4f, 38, ModParticles.PAPER.get(), foe -> Hazards.shove(foe, landing, 0.7, 0.5));
            }
        }

        @Override
        protected void release(LivingEntity target) {
            Vec3 way = landing.subtract(position());
            setDeltaMovement(way.x * 0.058, 0.82, way.z * 0.058);
            hasImpulse = true;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick == 20) {
                hazards.wave(position(), 7, 0.6f);
                playSound(ModSounds.BOSS_STOMP.get(), 2, 1.1f);
            }
        }
    }

    // --- Світло ліхтаря ---

    /** Присісти у високій траві або пшениці означає сховатися. */
    public static boolean isHidden(LivingEntity target) {
        BlockState state = target.level().getBlockState(target.blockPosition());
        return target.isShiftKeyDown() && (state.is(Blocks.TALL_GRASS) || state.is(Blocks.WHEAT) || state.is(Blocks.LARGE_FERN));
    }

    /** Куди зараз світить ліхтар, у радіанах. Під час обходу світло ходить колом. */
    public float beam(float partialTick) {
        return isOnRound() ? gauge() + Mth.TWO_PI / ROUND_LIGHT * partialTick : (Mth.lerp(partialTick, yHeadRotO, yHeadRot) + 90) * Mth.DEG_TO_RAD;
    }

    public boolean isOnRound() {
        return sign() > 0;
    }

    /** У третьому розділі ліхтар світить у два боки. */
    public boolean isDouble() {
        return sign() > 1;
    }

    private boolean isLit(LivingEntity target, float angle, float cone) {
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        if (way.length() > SIGHT + (isOnRound() ? 8 : 0) || isHidden(target)) {
            return false;
        }
        double cos = way.normalize().dot(new Vec3(Mth.cos(angle), 0, Mth.sin(angle)));
        return (cos > Mth.cos(cone) || isDouble() && cos < -Mth.cos(cone)) && hasLineOfSight(target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isBusy()) {
            noticed.clear();
            setSign(0);
            return;
        }
        List<LivingEntity> near = foes(position(), SIGHT + 8, 8);
        noticed.keySet().removeIf(id -> near.stream().noneMatch(foe -> foe.getUUID().equals(id)));
        float cone = isOnRound() ? CONE * 0.5f : CONE;
        for (LivingEntity foe : near) {
            int seen = noticed.getOrDefault(foe.getUUID(), 0);
            // Від'ємне число: вороння вже летіло й поки відпочиває.
            if (seen < 0) {
                seen++;
            } else {
                seen = isLit(foe, beam(0), cone) ? seen + (isOnRound() ? NOTICE : 1) : Math.max(0, seen - 1);
            }
            if (seen >= NOTICE) {
                crows(foe);
                seen = isOnRound() ? -25 : -90;
            }
            noticed.put(foe.getUUID(), seen);
        }
    }

    /** Вороняче пір'я летить згори туди, де людина стоїть. */
    private void crows(LivingEntity foe) {
        playSound(ModSounds.BOSS_CROWS.get(), 2, 0.9f + random.nextFloat() * 0.2f);
        int count = isOnRound() ? 5 : 3;
        for (int i = 0; i < count; i++) {
            Vec3 from = foe.position().add(random.nextGaussian() * 4, 8 + i, random.nextGaussian() * 4);
            UnheardShot.launch(this, Items.FEATHER, from, foe.getBoundingBox().getCenter().add(random.nextGaussian() * 0.4, 0, random.nextGaussian() * 0.4),
                    13 + i * 3, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.45f, false);
        }
    }

    /** Обхід: раз на одинадцять секунд ліхтар обводить усе поле. */
    @Override
    public void arenaTick(BossArena arena) {
        int time = arena.age() % ROUND;
        if (time == ROUND - ROUND_LIGHT) {
            LivingEntity target = getTarget();
            Vec3 way = target == null ? new Vec3(1, 0, 0) : target.position().subtract(position());
            setGauge((float) Math.atan2(way.z, way.x) + Mth.HALF_PI * 0.6f);
            setSign(chapter() >= 3 ? 2 : 1);
            playSound(ModSounds.BOSS_RATTLE.get(), 2, 0.7f);
        } else if (time > ROUND - ROUND_LIGHT && isOnRound()) {
            setGauge(gauge() + Mth.TWO_PI / ROUND_LIGHT);
        } else if (time == 0) {
            setSign(0);
        }
    }

    @Override
    public Component hint() {
        return isOnRound() ? Component.translatable("boss.bellwardens.field_watch.round") : super.hint();
    }
}
