package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.entity.Hazards;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.illia.bellwardens.expanse.BossArena;
import com.illia.bellwardens.expanse.BossArenas;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Основа всіх босів. Бій має три розділи: перший у звичайному світі, другий і третій усередині обширу боса.
 * Розділ не можна проскочити одним ударом. Прийоми описують нащадки: кожен має замах, дію й відпочинок.
 */
public abstract class GreatPromise extends Monster implements GeoEntity, Hazards.Source {
    /** Що видно на екрані просто зараз. */
    public enum Stage { NONE, WINDUP, ACT }

    /** Один прийом боса. */
    protected abstract static class Move {
        private final String name;
        private final int windup;
        private final int duration;
        private final int rest;

        protected Move(String name, int windup, int duration, int rest) {
            this.name = name;
            this.windup = windup;
            this.duration = duration;
            this.rest = rest;
        }

        protected abstract boolean ready(LivingEntity target);

        protected void prepare(LivingEntity target, int tick) {}

        protected void release(LivingEntity target) {}

        /** Кожен тік дії. Ціль могла зникнути, тоді target дорівнює null. */
        protected void act(LivingEntity target, int tick) {}

        protected void end() {}
    }

    public static final int RISE_TICKS = 60;
    private static final int GATHER_TICKS = 44;
    private static final int LEAVE_TICKS = 60;
    private static final int LONELY_TICKS = 400;
    private static final float STUNNED_DAMAGE = 1.5f;

    private static final EntityDataAccessor<Integer> CHAPTER = SynchedEntityData.defineId(GreatPromise.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(GreatPromise.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(GreatPromise.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STUN = SynchedEntityData.defineId(GreatPromise.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GATHER = SynchedEntityData.defineId(GreatPromise.class, EntityDataSerializers.INT);
    /** Ціле й дробове число, які кожен бос розуміє по-своєму. */
    private static final EntityDataAccessor<Integer> SIGN = SynchedEntityData.defineId(GreatPromise.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> GAUGE = SynchedEntityData.defineId(GreatPromise.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final PromiseKind kind;
    private final List<Move> moves;
    protected final Hazards hazards = new Hazards(this);
    private Move last;
    private int rest = 30;
    private int lonely;
    private boolean summoned;
    private boolean unbound;
    private boolean leaving;

    protected GreatPromise(EntityType<? extends GreatPromise> type, Level level, PromiseKind kind) {
        super(type, level);
        this.kind = kind;
        this.moves = createMoves();
        xpReward = 200;
        setPersistenceRequired();
    }

    protected abstract List<Move> createMoves();

    /** Правило обширу. Викликається щотіку, поки обшир діє. */
    public void arenaTick(BossArena arena) {}

    /** Гравець натиснув на щось в обширі: важіль або дзвін. Повертає true, якщо це частина бою. */
    public boolean onUse(BossArena arena, ServerPlayer player, BlockPos pos) {
        return false;
    }

    /** Гравець відповів власним обширом: правила завмирають, а бос губиться. */
    public void onAnswered() {
        stun(100);
    }

    /** Чи напружений зараз обшир: від цього темніє небо. */
    public boolean isTense() {
        return sign() > 0 && !isStunned();
    }

    /** Підказка під смугою здоров'я або null. */
    public Component hint() {
        return isStunned() ? Component.translatable("boss.bellwardens.stunned") : null;
    }

    public PromiseKind kind() {
        return kind;
    }

    public int chapter() {
        return entityData.get(CHAPTER);
    }

    public Stage stage() {
        return Stage.values()[entityData.get(STAGE)];
    }

    /** Назва прийому, який триває, або порожній рядок. */
    public String move() {
        int index = entityData.get(MOVE);
        return index < 0 || index >= moves.size() ? "" : moves.get(index).name;
    }

    /** Назва анімації прийому. */
    protected String gesture() {
        return move();
    }

    protected boolean isActing(String name) {
        return stage() == Stage.ACT && move().equals(name);
    }

    public int sign() {
        return entityData.get(SIGN);
    }

    protected void setSign(int value) {
        entityData.set(SIGN, value);
    }

    public float gauge() {
        return entityData.get(GAUGE);
    }

    protected void setGauge(float value) {
        entityData.set(GAUGE, value);
    }

    public boolean isStunned() {
        return entityData.get(STUN) > 0;
    }

    /** Бос розгубився: не б'ється й отримує в півтора раза більше шкоди. */
    public void stun(int ticks) {
        entityData.set(STUN, Math.max(entityData.get(STUN), ticks));
        hazards.clear();
        getNavigation().stop();
        playSound(ModSounds.BOSS_STUN.get(), 2, 1);
    }

    /** Бос саме з'являється або збирає сили перед новим розділом. */
    public boolean isGathering() {
        return entityData.get(GATHER) > 0;
    }

    /** Чи може бос зараз діяти. */
    protected boolean isBusy() {
        return isStunned() || isGathering() || isDeadOrDying();
    }

    // --- Прийоми ---

    private final class Perform extends Goal {
        private Move move;
        private int tick;

        private Perform() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (rest > 0 || isBusy() || target == null || !target.isAlive()) {
                return false;
            }
            List<Move> ready = moves.stream().filter(each -> each.ready(target)).toList();
            List<Move> fresh = ready.stream().filter(each -> each != last).toList();
            List<Move> choice = fresh.isEmpty() ? ready : fresh;
            move = choice.isEmpty() ? null : choice.get(random.nextInt(choice.size()));
            return move != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isBusy() && (tick >= move.windup || getTarget() != null) && tick < move.windup + move.duration;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            tick = 0;
            getNavigation().stop();
            entityData.set(MOVE, moves.indexOf(move));
            entityData.set(STAGE, Stage.WINDUP.ordinal());
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null && tick < move.windup) {
                return;
            }
            tick++;
            if (tick < move.windup) {
                face(target);
                move.prepare(target, tick);
            } else if (tick == move.windup) {
                entityData.set(STAGE, Stage.ACT.ordinal());
                move.release(target);
            } else {
                move.act(target, tick - move.windup);
            }
        }

        @Override
        public void stop() {
            entityData.set(STAGE, Stage.NONE.ordinal());
            entityData.set(MOVE, -1);
            move.end();
            last = move;
            // Що далі зайшов бій, то коротші паузи.
            rest = move.rest * (6 - chapter()) / 5;
        }
    }

    /** Поки бос приголомшений або збирає сили, він не робить нічого. */
    private final class Wait extends Goal {
        private Wait() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBusy();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    protected void face(LivingEntity target) {
        getLookControl().setLookAt(target, 12, 20);
        Vec3 way = target.position().subtract(position());
        turnTo((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 9);
    }

    protected void turnTo(float yaw, float speed) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, speed));
        yBodyRot = getYRot();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new Wait());
        goalSelector.addGoal(1, new Perform());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // --- Удари ---

    protected boolean isFoe(LivingEntity target) {
        if (target == this || !target.isAlive() || target instanceof Enemy || target instanceof ArmorStand || target.isInvulnerable()) {
            return false;
        }
        return target instanceof Player player ? !player.isCreative() && !player.isSpectator()
                : target == getTarget() || target instanceof Mob mob && mob.getTarget() == this;
    }

    @Override
    public List<LivingEntity> foes(Vec3 center, double radius, double height) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, height, radius),
                target -> isFoe(target) && target.position().subtract(center).horizontalDistance() <= radius + target.getBbWidth() / 2);
    }

    @Override
    public boolean strike(LivingEntity target, double factor) {
        return target.hurt(damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * factor));
    }

    /** Удар самого обширу: від нього ховає мале коло. */
    protected boolean strikeByExpanse(LivingEntity target, double factor) {
        return !SmallCircleEntity.isSheltered(target) && strike(target, factor);
    }

    @Override
    public int hazardColor() {
        return kind.color();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("action", "attack");
        return super.doHurtTarget(target);
    }

    protected void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    // --- Хід бою ---

    /** Викликано нагадуванням: якщо бій не відбудеться, річ повернеться. */
    public void markSummoned() {
        summoned = true;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group) {
        prepareFor((int) level.players().stream().filter(player -> !player.isSpectator() && player.distanceToSqr(this) < 48 * 48).count());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Кожен товариш поруч додає босові 60% здоров'я. */
    private void prepareFor(int fighters) {
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        double base = health.getBaseValue() * ServerConfig.BOSS_HEALTH.get() * (1 + 0.6 * Math.max(0, fighters - 1));
        health.setBaseValue(base);
        setHealth((float) base);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() * ServerConfig.BOSS_DAMAGE.get());
        entityData.set(GATHER, RISE_TICKS);
        playSound(ModSounds.BOSS_RISE.get(), 3, 1);
    }

    /** Здоров'я, нижче від якого бос не опуститься в цьому розділі. */
    private float floor() {
        return chapter() >= 3 ? 0 : getMaxHealth() * (3 - chapter()) / 3;
    }

    @Override
    public void setHealth(float health) {
        // Під час створення істоти даних ще немає, тоді й обмежувати нічого.
        if (moves != null && !level().isClientSide && !unbound && health < getHealth()) {
            health = Math.max(health, floor());
        }
        super.setHealth(health);
    }

    private void advance() {
        if (chapter() == 1) {
            Expanse foreign = ExpanseManager.at(this);
            if (foreign != null) {
                // Гравець забрав боса у свій обшир: спершу треба вирватися.
                foreign.weaken(Expanse.FULL_STRENGTH * 2);
                return;
            }
        }
        entityData.set(CHAPTER, chapter() + 1);
        entityData.set(GATHER, GATHER_TICKS);
        entityData.set(STUN, 0);
        hazards.clear();
        playSound(ModSounds.BOSS_RISE.get(), 3, 1 + 0.1f * chapter());
        RingOptions.send((ServerLevel) level(), position(), kind.color(), 16);
        if (chapter() == 2) {
            BossArenas.open(this);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        rest--;
        if (chapter() >= 2 && tickCount % 40 == 0) {
            // Після перезапуску світу або чужого обширу бос відкриває свій знову.
            BossArenas.reopen(this);
        }
        if (entityData.get(GATHER) > 0) {
            entityData.set(GATHER, entityData.get(GATHER) - 1);
            particles(ModParticles.PAPER.get(), getBoundingBox().getCenter(), 2, getBbWidth() * 0.4, 0.1);
        } else if (entityData.get(STUN) > 0) {
            entityData.set(STUN, entityData.get(STUN) - 1);
        } else if (chapter() < 3 && getHealth() <= floor() + 0.01f) {
            advance();
        }
        hazards.tick();
        watchCompany();
    }

    /** Коли битися вже нема з ким, бос відходить. */
    private void watchCompany() {
        boolean company = level().players().stream().anyMatch(player -> player.isAlive() && !player.isSpectator() && player.distanceToSqr(this) < 64 * 64);
        lonely = company ? 0 : lonely + 1;
        if (lonely > LONELY_TICKS) {
            retreat();
        }
    }

    /** Бос зникає без бою, а нагадування лишає там, де стояв. */
    public void retreat() {
        if (summoned) {
            spawnAtLocation(ModItems.REMINDERS.get(kind).get());
        }
        particles(ModParticles.PAPER.get(), getBoundingBox().getCenter(), 60, getBbWidth() * 0.5, 0.1);
        discard();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isGathering() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    /** Множник отриманої шкоди: приголомшеного боса ранити легше. */
    protected float vulnerability() {
        return isStunned() ? STUNNED_DAMAGE : 1;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        unbound = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean hurt = super.hurt(source, unbound ? amount : amount * vulnerability());
        unbound = false;
        return hurt;
    }

    // --- Кінець бою ---

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (leaving || chapter() < 3 || !(level() instanceof ServerLevel level)) {
            return;
        }
        leaving = true;
        hazards.clear();
        entityData.set(STAGE, Stage.NONE.ordinal());
        playSound(ModSounds.BOSS_FALL.get(), 4, 1);
        RingOptions.send(level, position(), RingOptions.AMBER, 24);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < 64 * 64 && !player.isSpectator() && !(player instanceof FakePlayer)) {
                BossRewards.give(player, this);
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel) {
            particles(ModParticles.PAPER.get(), getBoundingBox().getCenter(), 4, getBbWidth() * 0.5, 0.08);
            if (deathTime >= LEAVE_TICKS) {
                remove(RemovalReason.KILLED);
            }
        }
    }

    // --- Особливості тіла ---

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // Обіцянки не бояться висоти.
    }

    @Override
    public boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.UNHEARD_HURT.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.65f + random.nextFloat() * 0.08f;
    }

    // --- Збереження ---

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHAPTER, 1);
        builder.define(MOVE, -1);
        builder.define(STAGE, 0);
        builder.define(STUN, 0);
        builder.define(GATHER, 0);
        builder.define(SIGN, 0);
        builder.define(GAUGE, 0f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Chapter", chapter());
        tag.putInt("Gather", entityData.get(GATHER));
        tag.putBoolean("Summoned", summoned);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // Розділ потрібен до здоров'я, бо від нього залежить межа.
        entityData.set(CHAPTER, Math.max(1, tag.getInt("Chapter")));
        unbound = true;
        super.readAdditionalSaveData(tag);
        unbound = false;
        entityData.set(GATHER, tag.getInt("Gather"));
        summoned = tag.getBoolean("Summoned");
    }

    /** Для команди: доводить бій до межі розділу. */
    public void finishChapter() {
        entityData.set(GATHER, 0);
        setHealth(Math.max(1, floor()));
    }

    // --- Анімації ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String prefix = kind.getSerializedName() + ".";
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            RawAnimation animation = RawAnimation.begin();
            if (deathTime > 0) {
                animation.thenPlayAndHold(prefix + "leave");
            } else if (isGathering()) {
                animation.thenPlayAndHold(prefix + "gather");
            } else if (isStunned()) {
                animation.thenLoop(prefix + "stunned");
            } else if (stage() == Stage.WINDUP && !move().isEmpty()) {
                animation.thenPlayAndHold(prefix + gesture() + "_windup");
            } else if (stage() == Stage.ACT && !move().isEmpty()) {
                animation.thenLoop(prefix + gesture());
            } else {
                animation.thenLoop(prefix + (state.isMoving() ? "walk" : "idle"));
            }
            return state.setAndContinue(animation);
        }));
        controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().thenPlay(prefix + "attack")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
