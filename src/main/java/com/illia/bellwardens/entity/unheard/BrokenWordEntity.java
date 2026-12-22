package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowManager;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Порушене слово: обіцянка, яку забули, підіймається з Тихої Безодні й шукає того, хто її дав. Її можна здолати,
 * а можна вислухати: присісти поруч і не зводити з неї очей, поки вона ходить колом.
 */
public final class BrokenWordEntity extends PathfinderMob implements GeoEntity, Enemy {
    public static final int LISTEN_TICKS = 160;
    private static final double SEARCH = 48;
    private static final double LISTEN_DISTANCE = 7;
    private static final double CIRCLE_RADIUS = 3.2;
    private static final int LEAVE_TICKS = 24;
    /** Частка запасу відгону, яку забирає кожна секунда слухання. */
    private static final float WEIGHT = 0.05f;
    private static final EntityDataAccessor<Integer> HEARD = SynchedEntityData.defineId(BrokenWordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LEAVING = SynchedEntityData.defineId(BrokenWordEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("broken_word.idle");
    private static final RawAnimation DRIFT = RawAnimation.begin().thenLoop("broken_word.drift");
    private static final RawAnimation SPEAK = RawAnimation.begin().thenLoop("broken_word.speak");
    private static final RawAnimation LEAVE = RawAnimation.begin().thenPlayAndHold("broken_word.leave");
    private static final RawAnimation LASH = RawAnimation.begin().thenPlay("broken_word.lash");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerId;
    private Vow vow = Vow.LANTERN;
    private int offended;
    private int leaveTicks;

    public BrokenWordEntity(EntityType<? extends BrokenWordEntity> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 48);
    }

    /** Підіймається за кілька кроків за спиною того, хто порушив слово. */
    public static BrokenWordEntity rise(ServerPlayer owner, Vow vow) {
        BrokenWordEntity word = new BrokenWordEntity(ModEntities.BROKEN_WORD.get(), owner.level());
        word.ownerId = owner.getUUID();
        word.vow = vow;
        int level = WardenData.get(owner).level();
        word.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30 + 2 * level);
        word.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4 + 0.12 * level);
        word.setHealth(word.getMaxHealth());
        Vec3 spot = owner.position();
        for (int turn = 0; turn < 8; turn++) {
            Vec3 way = Vec3.directionFromRotation(0, owner.getYRot() + 180 + (turn % 2 == 0 ? 22 : -22) * turn).scale(7);
            double x = owner.getX() + way.x;
            double z = owner.getZ() + way.z;
            double ground = Targets.surface(owner.level(), x, owner.getY(), z, 3, 6);
            if (!Double.isNaN(ground) && owner.level().noCollision(word, word.getDimensions(Pose.STANDING).makeBoundingBox(x, ground + 0.05, z))) {
                spot = new Vec3(x, ground, z);
                break;
            }
        }
        word.moveTo(spot.x, spot.y, spot.z, owner.getYRot(), 0);
        owner.level().addFreshEntity(word);
        owner.level().playSound(null, word.blockPosition(), ModSounds.WORD_RISE.get(), SoundSource.HOSTILE, 1.4f, 1);
        owner.displayClientMessage(Component.translatable("message.bellwardens.word_rises"), true);
        return word;
    }

    /** Порушене слово цього гравця десь поруч або null. */
    public static BrokenWordEntity of(ServerPlayer owner) {
        return owner.level().getEntitiesOfClass(BrokenWordEntity.class, owner.getBoundingBox().inflate(SEARCH),
                word -> word.isAlive() && word.isOwnedBy(owner)).stream().findFirst().orElse(null);
    }

    public boolean isOwnedBy(Player player) {
        return player.getUUID().equals(ownerId);
    }

    /** Яка частка сказаного вже вислухана, від 0 до 1. */
    public float heard() {
        return (float) entityData.get(HEARD) / LISTEN_TICKS;
    }

    public boolean isLeaving() {
        return entityData.get(LEAVING);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isLeaving()) {
            fade();
            return;
        }
        if (!(ownerId != null && level().getPlayerByUUID(ownerId) instanceof ServerPlayer owner) || distanceToSqr(owner) > SEARCH * SEARCH) {
            // Слово нікуди не дінеться: воно підійметься знову поруч із боржником.
            discard();
            return;
        }
        offended = Math.max(0, offended - 1);
        int heard = entityData.get(HEARD);
        if (isListening(owner)) {
            speak(owner, heard + 1);
        } else {
            entityData.set(HEARD, Math.max(0, heard - 2));
            setTarget(owner.isAlive() && !owner.isCreative() && !owner.isSpectator() ? owner : null);
        }
    }

    /** Чи справді гравець слухає: присів, поруч, дивиться на слово й давно його не бив. */
    public boolean isListening(ServerPlayer owner) {
        if (offended > 0 || !owner.isShiftKeyDown() || !owner.isAlive() || distanceToSqr(owner) > LISTEN_DISTANCE * LISTEN_DISTANCE) {
            return false;
        }
        Vec3 way = getBoundingBox().getCenter().subtract(owner.getEyePosition()).normalize();
        return owner.getLookAngle().dot(way) > 0.8;
    }

    private void speak(ServerPlayer owner, int heard) {
        setTarget(null);
        entityData.set(HEARD, heard);
        double angle = Math.atan2(getZ() - owner.getZ(), getX() - owner.getX()) + 0.35;
        getNavigation().stop();
        getMoveControl().setWantedPosition(owner.getX() + Math.cos(angle) * CIRCLE_RADIUS, getY(),
                owner.getZ() + Math.sin(angle) * CIRCLE_RADIUS, 0.45);
        getLookControl().setLookAt(owner, 30, 30);
        if (heard % 5 == 0) {
            Vec3 mouth = position().add(0, 1.5, 0);
            Vec3 way = owner.getEyePosition().subtract(mouth).scale(0.12);
            ((ServerLevel) level()).sendParticles(ModParticles.PAPER.get(), mouth.x, mouth.y, mouth.z, 0, way.x, way.y, way.z, 1);
        }
        if (heard % 20 == 1) {
            // Чуже слово важке: кожна секунда забирає трохи відгону.
            WardenData data = WardenData.get(owner);
            data.setEnergy(data.energy() - data.maxEnergy() * WEIGHT);
            playSound(ModSounds.WORD_WHISPER.get(), 1, 0.85f + 0.3f * heard());
        }
        if (heard >= LISTEN_TICKS) {
            depart(owner, true);
        }
    }

    /** Слово йде: борг закрито. */
    public void depart(ServerPlayer owner, boolean heard) {
        if (isLeaving()) {
            return;
        }
        entityData.set(LEAVING, true);
        setTarget(null);
        getNavigation().stop();
        VowManager.settle(owner, vow, heard);
        playSound(heard ? ModSounds.WORD_REST.get() : ModSounds.WORD_RISE.get(), 1.2f, 1);
    }

    private void fade() {
        setDeltaMovement(Vec3.ZERO);
        ((ServerLevel) level()).sendParticles(ModParticles.PAPER.get(), getX(), getY() + 1, getZ(), 3, 0.35, 0.6, 0.35, 0.04);
        if (++leaveTicks >= LEAVE_TICKS) {
            discard();
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("action", "lash");
        playSound(ModSounds.KNOT_SNARE.get(), 0.8f, 0.7f);
        return super.doHurtTarget(target);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target instanceof Player player && isOwnedBy(player) && super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isLeaving() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof Player) {
            offended = 60;
            entityData.set(HEARD, 0);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            if (ownerId != null && level.getPlayerByUUID(ownerId) instanceof ServerPlayer owner) {
                VowManager.settle(owner, vow, false);
            }
            level.sendParticles(ModParticles.THREAD.get(), getX(), getY() + 1, getZ(), 40, 0.4, 0.7, 0.4, 0.2);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypeTags.IS_FALL)
                || super.isInvulnerableTo(source);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.WORD_WHISPER.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.VOW_FRAY.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.VOW_BREAK.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Воно не ступає, а волочить кінці мотузок.
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HEARD, 0);
        builder.define(LEAVING, false);
    }

    // У файл світу слово не пишеться, але цими даними гра переносить його між вимірами.
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putString("Vow", vow.name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            ownerId = tag.getUUID("Owner");
        }
        for (Vow each : Vow.values()) {
            if (each.name().equals(tag.getString("Vow"))) {
                vow = each;
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, state -> state.setAndContinue(isLeaving() ? LEAVE
                : entityData.get(HEARD) > 4 ? SPEAK : state.isMoving() ? DRIFT : IDLE)));
        controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP).triggerableAnim("lash", LASH));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
