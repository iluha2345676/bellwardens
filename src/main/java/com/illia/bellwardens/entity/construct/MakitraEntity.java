package com.illia.bellwardens.entity.construct;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clay.ClayWork;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Макітра: глиняний горщик на ногах. Приманює ворогів, буцає їх боком, а розбившись, обляпує все довкола глиною. */
public final class MakitraEntity extends PathfinderMob implements GeoEntity, OwnableEntity {
    private static final EntityDataAccessor<Boolean> FIRED =
            SynchedEntityData.defineId(MakitraEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double GUARD_RADIUS = 14;
    private static final double TAUNT_RADIUS = 9;
    private static final double LEASH = 24;
    private static final float SPLATTER_RADIUS = 3.5f;

    private static final RawAnimation APPEAR = RawAnimation.begin().thenPlay("makitra.appear");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("makitra.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("makitra.walk");
    private static final RawAnimation BUTT = RawAnimation.begin().thenPlay("makitra.butt");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerId;
    private float damage;
    private int life;

    public MakitraEntity(EntityType<? extends MakitraEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.FOLLOW_RANGE, 24);
    }

    public static MakitraEntity create(AbilityContext context) {
        MakitraEntity makitra = new MakitraEntity(ModEntities.MAKITRA.get(), context.level());
        ServerPlayer player = context.player();
        makitra.ownerId = player.getUUID();
        makitra.damage = context.damage();
        makitra.life = context.stats().duration();
        Vec3 spot = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(1.6));
        double ground = Targets.surface(context.level(), spot.x, spot.y, spot.z, 1, 3);
        makitra.moveTo(spot.x, Double.isNaN(ground) ? spot.y : ground, spot.z, player.getYRot(), 0);
        makitra.setYHeadRot(player.getYRot());
        context.level().playSound(null, makitra.blockPosition(), ModSounds.CLAY_KNEAD.get(), SoundSource.PLAYERS, 1, 0.8f);
        return makitra;
    }

    /** Попередня Макітра розсипається без сплеску. */
    public static void dismissAll(ServerPlayer owner) {
        for (Entity entity : owner.serverLevel().getAllEntities()) {
            if (entity instanceof MakitraEntity makitra && makitra.isOwnedBy(owner)) {
                makitra.crumble();
            }
        }
    }

    public boolean isOwnedBy(ServerPlayer player) {
        return player.getUUID().equals(ownerId);
    }

    @Override
    public UUID getOwnerUUID() {
        return ownerId;
    }

    public boolean isFired() {
        return entityData.get(FIRED);
    }

    /** Випал: з сирої стає череп'яною, удвічі міцнішою й сильнішою. */
    public void fire() {
        if (isFired()) {
            heal(4);
            return;
        }
        entityData.set(FIRED, true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(48);
        getAttribute(Attributes.ARMOR).setBaseValue(10);
        heal(48);
        damage *= 1.75f;
        playSound(ModSounds.CLAY_BAKE.get(), 1, 0.8f);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level().getPlayerByUUID(ownerId == null ? getUUID() : ownerId) instanceof ServerPlayer owner) || --life <= 0) {
            crumble();
            return;
        }
        if (distanceToSqr(owner) > LEASH * LEASH) {
            teleportTo(owner.getX(), owner.getY(), owner.getZ());
        }
        if (tickCount % 10 == 0) {
            chooseTarget(owner);
            if (getTarget() == null && distanceToSqr(owner) > 16) {
                getNavigation().moveTo(owner, 1.2);
            }
        }
        if (tickCount % 40 == 0) {
            // Стукіт порожнього горщика дратує: вороги повертаються до Макітри.
            for (LivingEntity foe : Targets.foesAround(owner, position(), TAUNT_RADIUS, 4)) {
                if (foe instanceof Mob mob && mob.getTarget() == owner) {
                    mob.setTarget(this);
                }
            }
        }
    }

    private void chooseTarget(ServerPlayer owner) {
        LivingEntity target = getTarget();
        if (target == null || !Targets.canHurt(owner, target) || target.distanceToSqr(owner) > LEASH * LEASH) {
            setTarget(Targets.foesAround(owner, owner.position(), GUARD_RADIUS, 6).stream()
                    .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null));
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity living)
                || !(level().getPlayerByUUID(ownerId) instanceof ServerPlayer owner) || !Targets.canHurt(owner, living)) {
            return false;
        }
        triggerAnim("action", "butt");
        ClayWork.smear(living, 1);
        boolean hurt = Targets.hurt(owner, this, living, damage);
        Vec3 away = living.position().subtract(position()).multiply(1, 0, 1).normalize();
        Targets.push(living, living.getDeltaMovement().add(away.scale(0.35)).add(0, 0.15, 0));
        playSound(ModSounds.CLAY_SPLAT.get(), 0.8f, isFired() ? 1.3f : 1);
        return hurt;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Господар і його друзі свій горщик не розіб'ють.
        if (level().getPlayerByUUID(ownerId == null ? getUUID() : ownerId) instanceof ServerPlayer owner
                && source.getEntity() instanceof LivingEntity attacker && Targets.isFriend(owner, attacker)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            if (level.getPlayerByUUID(ownerId) instanceof ServerPlayer owner) {
                ClayWork.splatter(owner, level, position().add(0, 0.6, 0), SPLATTER_RADIUS);
            }
            crumble();
        }
    }

    private void crumble() {
        ((ServerLevel) level()).sendParticles(ModParticles.POTSHERD.get(), getX(), getY() + 0.6, getZ(), 30, 0.4, 0.4, 0.4, 0.2);
        playSound(ModSounds.CLAY_CRACK.get(), 1, 0.9f);
        discard();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CLAY_CRACK.get();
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
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FIRED, false);
    }

    // У файл світу Макітра не потрапляє, але переходить з господарем до обширу, і тоді гра переписує її через ці дані.
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putFloat("Damage", damage);
        tag.putInt("Life", life);
        tag.putBoolean("Fired", isFired());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            ownerId = tag.getUUID("Owner");
        }
        damage = tag.getFloat("Damage");
        life = tag.getInt("Life");
        entityData.set(FIRED, tag.getBoolean("Fired"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 4, state -> tickCount < 14
                ? state.setAndContinue(APPEAR) : state.setAndContinue(state.isMoving() ? WALK : IDLE)));
        controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP).triggerableAnim("butt", BUTT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
