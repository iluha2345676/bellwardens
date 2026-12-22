package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clock.ClockWork;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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

/** Механічна зозуля. Дзьобає ворогів по черзі, а повернувшись до руки, віддає трохи відгону. */
public final class CuckooEntity extends AbilityEntity implements ClockWork, GeoEntity {
    private static final EntityDataAccessor<Boolean> PECKING =
            SynchedEntityData.defineId(CuckooEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("cuckoo.fly");
    private static final RawAnimation PECK = RawAnimation.begin().thenPlay("cuckoo.peck");
    private static final double SPEED = 0.75;
    private static final double TURN = 0.3;
    private static final int PECKS = 3;
    private static final int HOP_TICKS = 6;
    private static final int LIFETIME = 200;
    private static final float REWARD = 8;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private LivingEntity target;
    private UUID last;
    private double range;
    private int pecks;
    private int hopUntil;
    private int life = LIFETIME;

    public CuckooEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static CuckooEntity create(AbilityContext context, int coils) {
        CuckooEntity bird = new CuckooEntity(ModEntities.CUCKOO.get(), context.level());
        bird.init(context);
        bird.range = context.stats().radius();
        bird.pecks = PECKS + coils;
        ServerPlayer player = context.player();
        Vec3 look = player.getLookAngle();
        bird.setPos(player.getEyePosition().add(look.scale(0.7)).add(0, -0.2, 0));
        bird.setDeltaMovement(look.scale(SPEED));
        bird.setYRot(player.getYRot());
        context.level().playSound(null, player.blockPosition(), ModSounds.CLOCK_CUCKOO.get(), SoundSource.PLAYERS, 1, 1);
        return bird;
    }

    @Override
    public void rewind(int ticks) {
        pecks += ticks / 40;
        life += ticks;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            fallApart();
            return;
        }
        if (tickCount >= hopUntil) {
            entityData.set(PECKING, false);
            if (pecks > 0 && (target == null || !Targets.canHurt(owner, target))) {
                target = choose(owner);
            }
            if (pecks <= 0 || target == null && tickCount > 14) {
                comeHome(owner);
                return;
            }
        }
        Vec3 goal = target == null ? position().add(getDeltaMovement()) : target.position().add(0, target.getBbHeight() * 0.8, 0);
        steer(goal);
        if (target != null && tickCount >= hopUntil && position().distanceTo(goal) < 1 + target.getBbWidth() / 2) {
            peck(owner);
        }
    }

    /** Найближчий ворог, але не той, кого щойно дзьобнула, якщо є інші. */
    private LivingEntity choose(ServerPlayer owner) {
        List<LivingEntity> foes = Targets.foesAround(owner, tickCount < 3 ? owner.position().add(owner.getLookAngle().scale(range / 2)) : position(), range, range);
        return foes.stream().min(Comparator.comparing((LivingEntity foe) -> foe.getUUID().equals(last))
                .thenComparingDouble(foe -> foe.distanceToSqr(this))).orElse(null);
    }

    private void steer(Vec3 goal) {
        Vec3 way = goal.subtract(position());
        if (way.lengthSqr() > 1.0E-4) {
            setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(Math.min(SPEED, way.length())), TURN));
        }
        setPos(position().add(getDeltaMovement()));
        setYRot((float) Math.toDegrees(-Mth.atan2(getDeltaMovement().x, getDeltaMovement().z)));
    }

    private void peck(ServerPlayer owner) {
        target.invulnerableTime = 0;
        Targets.hurt(owner, this, target, damage);
        last = target.getUUID();
        target = null;
        pecks--;
        hopUntil = tickCount + HOP_TICKS;
        entityData.set(PECKING, true);
        // Після удару пташка відскакує вгору, щоб зайти на наступну ціль.
        setDeltaMovement(getDeltaMovement().multiply(-0.4, 0, -0.4).add(0, 0.45, 0));
        ((ServerLevel) level()).sendParticles(ModParticles.COG.get(), getX(), getY(), getZ(), 3, 0.1, 0.1, 0.1, 0.08);
        level().playSound(null, blockPosition(), ModSounds.CLOCK_CUCKOO.get(), SoundSource.PLAYERS, 0.8f, 1.25f);
    }

    private void comeHome(ServerPlayer owner) {
        Vec3 hand = owner.position().add(0, 1.2, 0);
        steer(hand);
        if (position().distanceTo(hand) < 1.1) {
            WardenData data = WardenData.get(owner);
            data.setEnergy(data.energy() + REWARD);
            level().playSound(null, blockPosition(), ModSounds.CLOCK_WIND.get(), SoundSource.PLAYERS, 0.7f, 1.4f);
            discard();
        }
    }

    private void fallApart() {
        ((ServerLevel) level()).sendParticles(ModParticles.COG.get(), getX(), getY(), getZ(), 10, 0.2, 0.2, 0.2, 0.1);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PECKING, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 1, state -> state.setAndContinue(entityData.get(PECKING) ? PECK : FLY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
