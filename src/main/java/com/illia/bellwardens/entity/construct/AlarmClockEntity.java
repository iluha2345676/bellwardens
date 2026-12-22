package com.illia.bellwardens.entity.construct;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clock.ClockWork;
import java.util.Comparator;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Будильник на ніжках. Біжить до найближчого ворога, цокає дедалі швидше, а тоді дзвонить на всю округу. */
public final class AlarmClockEntity extends AbilityEntity implements ClockWork, GeoEntity {
    /** Перші тіки він лише стає на ноги. */
    private static final int STAND_TICKS = 8;
    /** Стільки тіків триває сам дзвін. Число узгоджене з alarm_clock.ring. */
    public static final int RING_TICKS = 14;
    private static final EntityDataAccessor<Boolean> RINGING =
            SynchedEntityData.defineId(AlarmClockEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation RUN = RawAnimation.begin().thenPlay("alarm_clock.stand").thenLoop("alarm_clock.run");
    private static final RawAnimation RING = RawAnimation.begin().thenPlayAndHold("alarm_clock.ring");
    private static final double SPEED = 0.28;
    private static final double SIGHT = 18;
    private static final double CLOSE = 1.6;
    private static final int REWIND_TICKS = 60;
    private static final int STAGGER_TICKS = 30;
    private static final float WIDER = 0.6f;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float radius;
    private int fuse;
    private int rangAt = -1;

    public AlarmClockEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static AlarmClockEntity create(AbilityContext context, int coils) {
        AlarmClockEntity clock = new AlarmClockEntity(ModEntities.ALARM_CLOCK.get(), context.level());
        clock.init(context);
        clock.radius = context.stats().radius() + WIDER * coils;
        clock.fuse = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 spot = Targets.aimedGround(player, 3);
        clock.moveTo(spot.x, spot.y, spot.z, player.getYRot(), 0);
        context.level().playSound(null, clock.blockPosition(), ModSounds.CLOCK_WIND.get(), SoundSource.PLAYERS, 1, 0.8f);
        return clock;
    }

    /** Підзавод дає будильникові ще трохи побігати. */
    @Override
    public void rewind(int ticks) {
        if (rangAt < 0) {
            fuse += ticks / 2;
        }
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (rangAt >= 0) {
            if (tickCount > rangAt + RING_TICKS) {
                discard();
            }
            return;
        }
        int left = fuse - tickCount;
        if (left <= 0) {
            ring(owner);
            return;
        }
        if (tickCount % (left < 20 ? 3 : left < 40 ? 6 : 10) == 0) {
            level().playSound(null, blockPosition(), ModSounds.CLOCK_TICK.get(), SoundSource.PLAYERS, 0.8f, 1.5f);
        }
        if (tickCount > STAND_TICKS) {
            chase(owner);
        }
    }

    private void chase(ServerPlayer owner) {
        LivingEntity target = Targets.foesAround(owner, position(), SIGHT, 6).stream()
                .min(Comparator.comparingDouble(foe -> foe.distanceToSqr(this))).orElse(null);
        if (target == null) {
            return;
        }
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        setYRot((float) Math.toDegrees(-Mth.atan2(way.x, way.z)));
        if (way.length() < CLOSE) {
            return;
        }
        Vec3 next = position().add(way.normalize().scale(SPEED));
        double ground = Targets.surface(level(), next.x, next.y, next.z, 1, 4);
        // На стіну вище за блок ніжки не залізуть.
        if (!Double.isNaN(ground) && ground - getY() < 1.3) {
            setPos(next.x, Mth.lerp(ground > getY() ? 0.7 : 0.4, getY(), ground), next.z);
        }
    }

    private void ring(ServerPlayer owner) {
        rangAt = tickCount;
        entityData.set(RINGING, true);
        for (LivingEntity target : Targets.enemiesAround(owner, position(), radius, 3)) {
            Targets.hurt(owner, this, target, damage);
            target.addEffect(new MobEffectInstance(ModEffects.STAGGER, STAGGER_TICKS), owner);
        }
        ClockWork.rewindAll(owner, position(), radius * 2, REWIND_TICKS);
        RingOptions.send((ServerLevel) level(), position(), 0xF0C060, radius);
        RingOptions.send((ServerLevel) level(), position().add(0, 0.6, 0), 0xFFF0C8, radius * 0.7f);
        level().playSound(null, blockPosition(), ModSounds.CLOCK_ALARM.get(), SoundSource.PLAYERS, 1.5f, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RINGING, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 1, state -> state.setAndContinue(entityData.get(RINGING) ? RING : RUN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
