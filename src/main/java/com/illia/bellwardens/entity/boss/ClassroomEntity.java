package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.entity.unheard.UnheardShot;
import com.illia.bellwardens.expanse.BossArena;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Порожній Клас. Усі обіцяли зустрітися тут за двадцять років. На дошці з'являється завдання, і до дзвінка його треба виконати. */
public final class ClassroomEntity extends GreatPromise {
    /** Завдання на дошці. Кожне є окремим бітом, бо в третьому розділі їх два водночас. */
    public enum Task {
        SIT, DESK, QUIET, CLOSE;

        public int bit() {
            return 1 << ordinal();
        }

        public Component text() {
            return Component.translatable("boss.bellwardens.classroom." + name().toLowerCase(Locale.ROOT));
        }
    }

    private static final int LESSON = 230;
    private static final int THINK = 80;
    /** Стільки тіків після появи завдання «тихо» ще можна дочекатися власного удару. */
    private static final int GRACE = 14;
    private static final double NEAR_BOARD = 6;
    private static final int[] PAIRS = {Task.SIT.bit() | Task.CLOSE.bit(), Task.DESK.bit() | Task.QUIET.bit(),
            Task.SIT.bit() | Task.QUIET.bit(), Task.DESK.bit() | Task.SIT.bit()};

    private final Set<UUID> loud = new HashSet<>();
    private int thinking;
    private int lastTask;

    public ClassroomEntity(EntityType<? extends GreatPromise> type, Level level) {
        super(type, level, PromiseKind.CLASSROOM);
    }

    @Override
    protected List<Move> createMoves() {
        return List.of(new Chalk(), new Pointer(), new Desks(), new Dictation());
    }

    /** Крейда летить віялом. */
    private final class Chalk extends Move {
        private Chalk() {
            super("chalk", 18, 30, 60);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return !isAsking() && distanceTo(target) > 4 && distanceTo(target) < 22;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (target == null || tick % 9 != 1) {
                return;
            }
            Vec3 way = target.getBoundingBox().getCenter().subtract(position().add(0, 2.4, 0));
            for (int i = -2; i <= 2; i++) {
                Vec3 at = position().add(0, 2.4, 0).add(way.yRot(i * 0.22f + (tick % 18 == 1 ? 0 : 0.11f)));
                UnheardShot.launch(ClassroomEntity.this, Items.BONE, position().add(0, 2.4, 0), at, 13,
                        (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5f, false);
            }
            playSound(ModSounds.BOSS_CHALK.get(), 1.4f, 1.1f);
        }
    }

    /** Указка б'є вздовж прямої. */
    private final class Pointer extends Move {
        private Pointer() {
            super("pointer", 24, 16, 60);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return !isAsking() && distanceTo(target) < 11;
        }

        @Override
        protected void prepare(LivingEntity target, int tick) {
            if (tick == 6) {
                Vec3 way = target.position().subtract(position());
                hazards.lane(position(), way, 12, 1.1f, 1.4f, 20, ModParticles.LINT.get());
                if (chapter() >= 3) {
                    hazards.lane(position(), way.yRot(0.6f), 12, 1.1f, 1.4f, 26, ModParticles.LINT.get());
                    hazards.lane(position(), way.yRot(-0.6f), 12, 1.1f, 1.4f, 26, ModParticles.LINT.get());
                }
            }
        }

        @Override
        protected void release(LivingEntity target) {
            playSound(ModSounds.BOSS_SWEEP.get(), 2, 0.7f);
        }
    }

    /** Згори падають парти. */
    private final class Desks extends Move {
        private Desks() {
            super("desks", 22, 44, 80);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return !isAsking();
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (target == null || tick % 6 != 1) {
                return;
            }
            Vec3 at = target.position().add(target.getDeltaMovement().multiply(1, 0, 1).scale(6)).add(random.nextGaussian() * 1.6, 0, random.nextGaussian() * 1.6);
            hazards.mark(at, 1.9f, 0.9f, 26, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), null);
            playSound(ModSounds.BOSS_STOMP.get(), 0.8f, 1.5f);
        }
    }

    /** У першому розділі завдання дається як звичайний прийом. Парт тут немає, тому й вилізти нікуди. */
    private final class Dictation extends Move {
        private Dictation() {
            super("dictation", 12, 20, 60);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return chapter() == 1 && !isAsking() && distanceTo(target) < 16;
        }

        @Override
        protected void release(LivingEntity target) {
            Task[] choice = {Task.SIT, Task.QUIET, Task.CLOSE};
            ask(choice[random.nextInt(choice.length)].bit());
        }
    }

    // --- Завдання ---

    /** Завдання, що зараз на дошці, як набір бітів. */
    public int tasks() {
        return sign();
    }

    public boolean isAsking() {
        return sign() != 0;
    }

    private void ask(int tasks) {
        setSign(tasks);
        lastTask = tasks;
        thinking = 0;
        loud.clear();
        hazards.clear();
        playSound(ModSounds.BOSS_CHALK.get(), 2, 0.8f);
    }

    @Override
    public void arenaTick(BossArena arena) {
        if (arena.age() % LESSON != LESSON / 2 || isBusy()) {
            return;
        }
        int tasks;
        do {
            tasks = chapter() >= 3 ? PAIRS[random.nextInt(PAIRS.length)] : Task.values()[random.nextInt(Task.values().length)].bit();
        } while (tasks == lastTask);
        ask(tasks);
    }

    private boolean isDone(Task task, LivingEntity foe) {
        return switch (task) {
            case SIT -> foe.isShiftKeyDown();
            case DESK -> level().getBlockState(foe.getOnPos()).is(Blocks.SPRUCE_SLAB);
            case QUIET -> !loud.contains(foe.getUUID());
            case CLOSE -> foe.position().subtract(position()).horizontalDistance() < NEAR_BOARD;
        };
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!isAsking()) {
            return;
        }
        if (isBusy()) {
            setSign(0);
            return;
        }
        thinking++;
        setGauge(1 - (float) thinking / THINK);
        if (thinking < THINK) {
            return;
        }
        int tasks = tasks();
        setSign(0);
        playSound(ModSounds.BOSS_SCHOOL_BELL.get(), 2, 1);
        boolean everyone = true;
        List<LivingEntity> pupils = foes(position(), 40, 12);
        for (LivingEntity foe : pupils) {
            boolean done = Stream.of(Task.values()).filter(task -> (tasks & task.bit()) != 0).allMatch(task -> isDone(task, foe));
            if (!done) {
                everyone = false;
                if (strikeByExpanse(foe, 1.4)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80), this);
                    particles(ModParticles.LINT.get(), foe.getBoundingBox().getCenter(), 30, 0.4, 0.1);
                }
            }
        }
        if (everyone && !pupils.isEmpty()) {
            // Усі впоралися: починається перерва.
            stun(70);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAsking() && thinking > GRACE && source.getEntity() instanceof Player player) {
            loud.add(player.getUUID());
        }
        return hurt;
    }

    @Override
    public Component hint() {
        if (!isAsking()) {
            return super.hint();
        }
        MutableComponent text = Component.empty();
        for (Task task : Task.values()) {
            if ((tasks() & task.bit()) != 0) {
                text = text.getSiblings().isEmpty() ? text.append(task.text()) : text.append(" · ").append(task.text());
            }
        }
        return text;
    }
}
