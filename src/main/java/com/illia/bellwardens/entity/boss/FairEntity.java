package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.Hazards;
import com.illia.bellwardens.expanse.BossArena;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ярмарок. Обіцяв повернутися наступного літа. Кидає обручі, крутить гойдалки, а у своєму обширі ховається під одним із трьох наметів. */
public final class FairEntity extends GreatPromise {
    private static final double SWING_INNER = 3.2;
    private static final double SWING_OUTER = 7.8;
    private static final int GAME = 460;
    private static final int GAME_START = 200;
    private static final int GUESS_TICKS = 110;
    private static final int TENTS = 3;

    private final Set<UUID> rolled = new HashSet<>();
    private final List<FairTentEntity> tents = new ArrayList<>();
    private FairTentEntity shelter;
    private Vec3 heading = Vec3.ZERO;

    public FairEntity(EntityType<? extends GreatPromise> type, Level level) {
        super(type, level, PromiseKind.FAIR);
    }

    @Override
    protected List<Move> createMoves() {
        return List.of(new Hoops(), new Swings(), new Roll());
    }

    /** Поки триває гра, самого Ярмарку не видно і вдарити його не можна. */
    public boolean isHiding() {
        return sign() > 0;
    }

    @Override
    protected boolean isBusy() {
        return super.isBusy() || isHiding();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isHiding() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPickable() {
        return !isHiding() && super.isPickable();
    }

    /** Обручі падають туди, де стоять люди, і ще в кілька місць поруч. */
    private final class Hoops extends Move {
        private Hoops() {
            super("hoops", 20, 40, 70);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 20;
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick % 8 != 1) {
                return;
            }
            playSound(ModSounds.BOSS_HOOP.get(), 1.4f, 0.9f + tick * 0.01f);
            for (LivingEntity foe : foes(position(), 24, 8)) {
                hoop(foe.position());
            }
            if (target != null) {
                hoop(target.position().add(random.nextGaussian() * 3, 0, random.nextGaussian() * 3));
            }
        }

        private void hoop(Vec3 at) {
            hazards.mark(at, 1.6f, 0.7f, 24, new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.GOLD_NUGGET)),
                    foe -> foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), FairEntity.this));
        }
    }

    /** Гойдалки розлітаються на ланцюгах. Безпечно під самим возом або далеко від нього. */
    private final class Swings extends Move {
        private Swings() {
            super("swings", 28, 70, 80);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return distanceTo(target) < 9;
        }

        @Override
        protected void prepare(LivingEntity target, int tick) {
            if (tick % 7 == 1) {
                RingOptions.send((ServerLevel) level(), position(), kind().color(), (float) SWING_OUTER);
            }
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            if (tick % 9 != 1) {
                return;
            }
            playSound(ModSounds.BOSS_SWEEP.get(), 1.4f, 1.15f);
            for (LivingEntity foe : foes(position(), SWING_OUTER, 3)) {
                double distance = foe.position().subtract(position()).horizontalDistance();
                if (distance > SWING_INNER && strike(foe, 0.75)) {
                    Vec3 out = foe.position().subtract(position()).multiply(1, 0, 1).normalize();
                    Targets.push(foe, out.yRot(-1.1f).scale(0.8).add(0, 0.35, 0));
                }
            }
        }
    }

    /** Віз котиться вперед по прямій. */
    private final class Roll extends Move {
        private Roll() {
            super("roll", 26, 26, 70);
        }

        @Override
        protected boolean ready(LivingEntity target) {
            return onGround() && distanceTo(target) > 4 && distanceTo(target) < 20;
        }

        @Override
        protected void prepare(LivingEntity target, int tick) {
            if (tick == 12) {
                heading = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                hazards.lane(position(), heading, 18, 1.6f, 0, 14, ModParticles.LINT.get());
            }
        }

        @Override
        protected void release(LivingEntity target) {
            rolled.clear();
            playSound(ModSounds.BOSS_STOMP.get(), 2, 0.8f);
        }

        @Override
        protected void act(LivingEntity target, int tick) {
            setDeltaMovement(heading.x * 0.8, Math.min(0, getDeltaMovement().y), heading.z * 0.8);
            turnTo((float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90, 180);
            for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.5), FairEntity.this::isFoe)) {
                if (rolled.add(foe.getUUID()) && strike(foe, 1.3)) {
                    Targets.push(foe, heading.scale(0.9).add(0, 0.5, 0));
                }
            }
        }
    }

    // --- Гра в намети ---

    @Override
    public void arenaTick(BossArena arena) {
        int time = arena.age() % GAME;
        int swaps = chapter() >= 3 ? 9 : 6;
        int pace = chapter() >= 3 ? 11 : 16;
        int shown = 34;
        if (time == GAME_START && !isStunned() && !isGathering()) {
            startGame(arena);
        }
        if (!isHiding()) {
            return;
        }
        int played = time - GAME_START;
        int shuffled = shown + swaps * pace;
        if (played == shown) {
            setSign(2);
            tents.forEach(tent -> tent.setOpen(false));
        }
        if (played >= shown && played < shuffled && (played - shown) % pace == 0) {
            int first = random.nextInt(tents.size());
            int second = (first + 1 + random.nextInt(tents.size() - 1)) % tents.size();
            Vec3 place = tents.get(first).goal();
            tents.get(first).glideTo(tents.get(second).goal(), pace, true);
            tents.get(second).glideTo(place, pace, false);
            playSound(ModSounds.BOSS_HOOP.get(), 1, 1.3f);
        }
        if (played == shuffled) {
            setSign(3);
        }
        setPos(shelter.position());
        if (played >= shuffled + GUESS_TICKS) {
            // Ніхто не вгадав: Ярмарок вискакує сам.
            finishGame();
            hazards.wave(position(), 18, 1.1f);
            playSound(ModSounds.BOSS_STOMP.get(), 2, 1);
        }
    }

    private void startGame(BossArena arena) {
        discardTents();
        setSign(1);
        hazards.clear();
        for (int i = 0; i < TENTS; i++) {
            float angle = Mth.TWO_PI * i / TENTS + 0.5f;
            FairTentEntity tent = new FairTentEntity(ModEntities.FAIR_TENT.get(), level());
            Vec3 place = arena.centerVec().add(Mth.cos(angle) * 9, 1, Mth.sin(angle) * 9);
            tent.setPos(place);
            tent.place(this, place);
            tents.add(tent);
            level().addFreshEntity(tent);
        }
        shelter = tents.get(random.nextInt(TENTS));
        shelter.setOpen(true);
        setPos(shelter.position());
        playSound(ModSounds.BOSS_BARKER.get(), 2, 1);
    }

    /** Гравець ударив намет. Діє лише тоді, коли намети вже спинилися. */
    void guess(FairTentEntity tent, Player player) {
        if (sign() != 3) {
            return;
        }
        if (tent == shelter) {
            finishGame();
            stun(90);
            return;
        }
        particles(ModParticles.PAPER.get(), tent.position().add(0, 1.5, 0), 40, 0.8, 0.15);
        playSound(ModSounds.BOSS_HOOP.get(), 2, 0.6f);
        tents.remove(tent);
        tent.discard();
        if (strikeByExpanse(player, 0.8)) {
            Hazards.shove(player, tent.position(), 1, 0.4);
        }
    }

    @Override
    public void onAnswered() {
        finishGame();
        super.onAnswered();
    }

    private void finishGame() {
        setSign(0);
        discardTents();
        shelter = null;
    }

    private void discardTents() {
        tents.forEach(Entity::discard);
        tents.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        discardTents();
        super.remove(reason);
    }

    @Override
    public Component hint() {
        return switch (sign()) {
            case 1, 2 -> Component.translatable("boss.bellwardens.fair.watch");
            case 3 -> Component.translatable("boss.bellwardens.fair.guess");
            default -> super.hint();
        };
    }
}
