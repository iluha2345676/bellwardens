package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.Hazards;
import com.illia.bellwardens.entity.folk.StrayEntity;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.EnumSet;
import java.util.List;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
 * Основа всіх Нечутих. Істота б'ється, поки її не чують, але має прохання: хто принесе потрібну річ, а тоді присяде поруч
 * і дослухає забуту обіцянку до кінця, той відпустить її з миром. Прийоми описують нащадки через кроки замаху й дії.
 */
public abstract class Unheard extends Monster implements GeoEntity, Hazards.Source {
    /** Що істота робить просто зараз: від цього залежать анімація й малювання. */
    public enum Phase { NONE, WINDUP, ACT }

    private static final int CALM_TICKS = 300;
    private static final int LEAVE_TICKS = 26;
    private static final int DAWN_TICKS = 400;
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Unheard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEARD = SynchedEntityData.defineId(Unheard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CALM = SynchedEntityData.defineId(Unheard.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LEAVING = SynchedEntityData.defineId(Unheard.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> GIFTS = SynchedEntityData.defineId(Unheard.class, EntityDataSerializers.INT);
    /** Число, яке кожен вид розуміє по-своєму: жар чайника, кут променя, напрям вітру. */
    private static final EntityDataAccessor<Float> GAUGE = SynchedEntityData.defineId(Unheard.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final UnheardKind kind;
    private final Hazards hazards = new Hazards(this);
    protected int rest = 40;
    private int calmTicks;
    private int leaveTicks;
    private int dawnTicks;

    protected Unheard(EntityType<? extends Unheard> type, Level level, UnheardKind kind) {
        super(type, level);
        this.kind = kind;
        xpReward = 3 + 5 * kind.rank().ordinal() * kind.rank().ordinal();
    }

    public UnheardKind kind() {
        return kind;
    }

    // --- Прийом: замах, дія, відпочинок ---

    /** Скільки тіків триває замах. За цей час гравець має помітити прийом. */
    protected abstract int windup();

    protected abstract int duration();

    protected abstract int cooldown();

    protected abstract boolean canStart(LivingEntity target);

    /** Кожен тік замаху. */
    protected void prepare(LivingEntity target, int tick) {}

    /** Мить, коли замах завершено. */
    protected abstract void release(LivingEntity target);

    /** Кожен тік дії. Ціль може вже зникнути, тоді target дорівнює null. */
    protected void act(LivingEntity target, int tick) {}

    protected void end() {}

    public Phase phase() {
        return Phase.values()[entityData.get(PHASE)];
    }

    /** Замах і дія разом: одна ціль у списку поведінки, тож звичайний удар тим часом не заважає. */
    private final class Special extends Goal {
        private int tick;

        private Special() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return rest <= 0 && target != null && target.isAlive() && canStart(target);
        }

        @Override
        public boolean canContinueToUse() {
            boolean aimed = tick > windup() || getTarget() != null;
            return aimed && !isCalm() && tick < windup() + duration();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            tick = 0;
            getNavigation().stop();
            entityData.set(PHASE, Phase.WINDUP.ordinal());
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null && tick < windup()) {
                return;
            }
            tick++;
            if (tick < windup()) {
                getLookControl().setLookAt(target, 30, 30);
                prepare(target, tick);
            } else if (tick == windup()) {
                entityData.set(PHASE, Phase.ACT.ordinal());
                playSound(ModSounds.UNHEARD_ACTS.get(kind).get(), 1 + 0.25f * kind.rank().ordinal(), 0.95f + random.nextFloat() * 0.1f);
                release(target);
            } else {
                act(target, tick - windup());
            }
        }

        @Override
        public void stop() {
            entityData.set(PHASE, Phase.NONE.ordinal());
            rest = cooldown();
            end();
        }
    }

    /** Заспокоєна істота нікуди не йде й дивиться на того, хто її слухає. */
    private final class Listen extends Goal {
        private Listen() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP, Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            return isCalm() || isLeaving();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setTarget(null);
        }

        @Override
        public void tick() {
            Player near = level().getNearestPlayer(Unheard.this, 12);
            if (near != null) {
                getLookControl().setLookAt(near, 20, 20);
            }
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new Listen());
        goalSelector.addGoal(1, new Special());
        registerMovement();
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Unheard.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, StrayEntity.class, true));
    }

    protected void registerMovement() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
    }

    // --- Кого й як вона ранить ---

    protected boolean isFoe(LivingEntity target) {
        if (target == this || !target.isAlive() || target instanceof Enemy || target instanceof ArmorStand) {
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

    /** Удар із часткою звичайної сили. Повертає true, якщо ціль його не відбила. */
    @Override
    public boolean strike(LivingEntity target, double factor) {
        float amount = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * factor);
        return target.hurt(damageSources().mobAttack(this), amount);
    }

    protected void shove(LivingEntity target, Vec3 from, double strength, double lift) {
        Hazards.shove(target, from, strength, lift);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("action", "attack");
        return super.doHurtTarget(target);
    }

    /** Звукова хвиля по землі. Її видно як коло, і її можна перестрибнути. */
    protected void wave(Vec3 center, float radius, float factor) {
        hazards.wave(center, radius, factor);
    }

    @Override
    public int hazardColor() {
        return kind.rank().color();
    }

    protected void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    // --- Щотикове життя ---

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isLeaving()) {
            setDeltaMovement(getDeltaMovement().multiply(0.6, 0.6, 0.6));
            particles(ModParticles.PAPER.get(), getBoundingBox().getCenter(), 1 + kind.rank().ordinal(), 0.25 * getBbWidth(), 0.05);
            if (++leaveTicks >= LEAVE_TICKS) {
                discard();
            }
            return;
        }
        rest--;
        hazards.tick();
        if (isCalm()) {
            tickCalm();
        }
        if (tickCount % 20 == 0) {
            meet();
        }
        fadeAtDawn();
    }

    /** Удень Нечуті тануть, якщо ніхто не тримає їх розмовою чи боєм. */
    private void fadeAtDawn() {
        boolean dawn = level().isDay() && level().canSeeSky(blockPosition()) && getTarget() == null && !isCalm() && !isPersistenceRequired() && !hasCustomName();
        dawnTicks = dawn ? dawnTicks + 1 : 0;
        if (dawnTicks > DAWN_TICKS) {
            particles(ModParticles.LINT.get(), getBoundingBox().getCenter(), 14, 0.4 * getBbWidth(), 0.04);
            discard();
        }
    }

    private void meet() {
        for (Player player : level().players()) {
            if (player instanceof ServerPlayer server && !server.isSpectator() && Sense.clarity(server, this) >= 1 && server.hasLineOfSight(this)) {
                WardenData data = WardenData.get(server);
                if (data.bestiary().meet(kind)) {
                    data.markDirty();
                    server.displayClientMessage(Component.translatable("message.bellwardens.unheard_met", kind.displayName()), true);
                }
            }
        }
    }

    // --- Подарунок і вислуховування ---

    public boolean isCalm() {
        return entityData.get(CALM);
    }

    public boolean isLeaving() {
        return entityData.get(LEAVING);
    }

    /** Яка частка історії вже прозвучала, від 0 до 1. */
    public float heard() {
        return Math.min(1, (float) entityData.get(HEARD) / kind.rank().story());
    }

    public int gifts() {
        return entityData.get(GIFTS);
    }

    protected void setGauge(float value) {
        entityData.set(GAUGE, value);
    }

    public float gauge() {
        return entityData.get(GAUGE);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isCalm() || isLeaving() || !kind.gift().test(stack)) {
            return super.mobInteract(player, hand);
        }
        if (player instanceof ServerPlayer server) {
            accept(server, stack);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Бере одну річ. Коли їх досить, істота спиняється й чекає, що її вислухають. */
    public void accept(ServerPlayer player, ItemStack stack) {
        stack.consume(1, player);
        int gifts = gifts() + 1;
        entityData.set(GIFTS, gifts);
        playSound(ModSounds.UNHEARD_GIFT.get(), 1, 0.9f + 0.3f * gifts / kind.giftCount());
        particles(ModParticles.NOTCH.get(), getBoundingBox().getCenter(), 6, 0.3 * getBbWidth(), 0.05);
        if (gifts >= kind.giftCount()) {
            calm();
            player.displayClientMessage(Component.translatable("message.bellwardens.unheard_calm", kind.displayName()), true);
        } else {
            player.displayClientMessage(Component.translatable("message.bellwardens.unheard_gift", gifts, kind.giftCount()), true);
        }
    }

    private void calm() {
        entityData.set(CALM, true);
        entityData.set(PHASE, Phase.NONE.ordinal());
        entityData.set(HEARD, 0);
        calmTicks = CALM_TICKS;
        hazards.clear();
        setTarget(null);
        setLastHurtByMob(null);
        getNavigation().stop();
    }

    private void upset() {
        entityData.set(CALM, false);
        entityData.set(HEARD, 0);
        entityData.set(GIFTS, 0);
        rest = 30;
    }

    private void tickCalm() {
        ServerPlayer listener = level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(6), this::isHeardBy).stream().findFirst().orElse(null);
        if (listener == null) {
            entityData.set(HEARD, Math.max(0, entityData.get(HEARD) - 1));
            if (--calmTicks <= 0) {
                upset();
            }
            return;
        }
        int heard = entityData.get(HEARD) + 1;
        entityData.set(HEARD, heard);
        if (heard % 20 == 1) {
            playSound(ModSounds.WORD_WHISPER.get(), 1, 1.3f - 0.13f * kind.rank().ordinal() + 0.2f * heard());
        }
        if (heard >= kind.rank().story()) {
            depart(listener);
        }
    }

    /** Слухати означає присісти поруч і не зводити з істоти очей. */
    public boolean isHeardBy(Player player) {
        if (!player.isShiftKeyDown() || !player.isAlive() || player.isSpectator() || !player.hasLineOfSight(this)) {
            return false;
        }
        Vec3 way = getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize();
        return player.getLookAngle().dot(way) > 0.75;
    }

    /** Обіцянку почуто: істота йде назавжди й лишає подяку. */
    public void depart(ServerPlayer listener) {
        if (isLeaving()) {
            return;
        }
        entityData.set(LEAVING, true);
        playSound(ModSounds.WORD_REST.get(), 1 + 0.2f * kind.rank().ordinal(), 1.15f - 0.08f * kind.rank().ordinal());
        RingOptions.send((ServerLevel) level(), position(), RingOptions.AMBER, 3 + 2 * kind.rank().ordinal());
        dropFromLootTable(damageSources().playerAttack(listener), true);
        UnheardRewards.heard(listener, this);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isLeaving() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && isCalm() && source.getEntity() instanceof LivingEntity) {
            upset();
        }
        return hurt;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isCalm() && !isLeaving() && super.canAttack(target);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel) {
            particles(ModParticles.PAPER.get(), getBoundingBox().getCenter(), 10 + 8 * kind.rank().ordinal(), 0.35 * getBbWidth(), 0.1);
            if (source.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
                UnheardRewards.silenced(player, this);
            }
        }
    }

    // --- Звуки й збереження ---

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.UNHEARD_VOICES.get(kind.rank()).get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.UNHEARD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.UNHEARD_FADE.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.25f - 0.12f * kind.rank().ordinal() + random.nextFloat() * 0.1f;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 0);
        builder.define(HEARD, 0);
        builder.define(CALM, false);
        builder.define(LEAVING, false);
        builder.define(GIFTS, 0);
        builder.define(GAUGE, 0f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Gifts", gifts());
        tag.putInt("Calm", isCalm() ? calmTicks : 0);
        tag.putInt("Heard", entityData.get(HEARD));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(GIFTS, tag.getInt("Gifts"));
        calmTicks = tag.getInt("Calm");
        entityData.set(CALM, calmTicks > 0);
        entityData.set(HEARD, tag.getInt("Heard"));
    }

    // --- Анімації ---

    private RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(kind.getSerializedName() + "." + name);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = loop("idle");
        RawAnimation walk = loop("walk");
        RawAnimation calm = loop("calm");
        RawAnimation act = loop("act");
        RawAnimation windup = RawAnimation.begin().thenPlayAndHold(kind.getSerializedName() + ".windup");
        RawAnimation leave = RawAnimation.begin().thenPlayAndHold(kind.getSerializedName() + ".leave");
        controllers.add(new AnimationController<>(this, "main", 4, state -> state.setAndContinue(isLeaving() ? leave : isCalm() ? calm
                : phase() == Phase.WINDUP ? windup : phase() == Phase.ACT ? act : state.isMoving() ? walk : idle)));
        controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().thenPlay(kind.getSerializedName() + ".attack")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
