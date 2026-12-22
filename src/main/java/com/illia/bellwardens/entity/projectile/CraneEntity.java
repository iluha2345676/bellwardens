package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rust.Scrap;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Гак крана на ланцюгу. Опускається на ворога, підіймає його, несе туди, куди дивиться господар, і розтискається. */
public final class CraneEntity extends AbilityEntity {
    public static final float CHAIN = 8;
    private static final int LOWER_TICKS = 10;
    private static final int LIFT_TICKS = 16;
    private static final int CARRY_TICKS = 34;
    private static final int WAIT_TICKS = 50;
    private static final int FALL_LIMIT = 50;
    private static final int LEAVE_TICKS = 12;
    private static final double HEIGHT = 5;
    private static final double GRAB = 2;
    private static final double SPEED = 0.8;
    /** Ширшого за це ворога гак не втримає й лише вдарить. */
    private static final float WIDEST = 2.2f;
    private static final int STAGGER_TICKS = 30;

    private LivingEntity load;
    private Vec3 ground = Vec3.ZERO;
    private double range;
    private int grabbedAt = -1;
    private int releasedAt = -1;
    private int doneAt = -1;

    public CraneEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static CraneEntity create(AbilityContext context) {
        CraneEntity crane = new CraneEntity(ModEntities.CRANE.get(), context.level());
        crane.init(context);
        crane.range = context.stats().radius();
        ServerPlayer player = context.player();
        List<LivingEntity> seen = BeeEntity.inSight(player, crane.range);
        crane.ground = seen.isEmpty() ? Targets.aimedGround(player, crane.range) : seen.getFirst().position();
        crane.moveTo(crane.ground.x, crane.ground.y + HEIGHT + 3, crane.ground.z, player.getYRot(), 0);
        context.level().playSound(null, BlockPos.containing(crane.ground), ModSounds.RUST_CRANE.get(), SoundSource.PLAYERS, 1.2f, 1);
        return crane;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (doneAt >= 0) {
            setPos(position().add(0, 0.35, 0));
            if (tickCount - doneAt > LEAVE_TICKS) {
                discard();
            }
        } else if (grabbedAt < 0) {
            lower(owner);
        } else if (load == null || !Targets.canHurt(owner, load)) {
            finish(owner);
        } else if (releasedAt < 0) {
            carry(owner);
        } else {
            watchFall(owner);
        }
    }

    private void lower(ServerPlayer owner) {
        LivingEntity near = Targets.enemiesAround(owner, ground, GRAB, 3).stream()
                .min(Comparator.comparingDouble(foe -> foe.position().distanceToSqr(ground))).orElse(null);
        Vec3 goal = near == null ? ground.add(0, 1.6, 0) : near.position().add(0, near.getBbHeight(), 0);
        if (near != null) {
            ground = near.position();
        }
        setPos(position().lerp(goal, Math.min(1, 1.0 / Math.max(1, LOWER_TICKS - tickCount))));
        if (tickCount >= LOWER_TICKS && near != null) {
            load = near;
            grabbedAt = tickCount;
            level().playSound(null, blockPosition(), ModSounds.RUST_CLANK.get(), SoundSource.PLAYERS, 1.2f, 0.7f);
            if (near.getBbWidth() > WIDEST) {
                crash(owner);
            }
        } else if (tickCount > WAIT_TICKS) {
            finish(owner);
        }
    }

    private void carry(ServerPlayer owner) {
        int time = tickCount - grabbedAt;
        Vec3 goal = ground.add(0, HEIGHT, 0);
        if (time > LIFT_TICKS) {
            Vec3 look = Targets.aimedGround(owner, range);
            goal = new Vec3(look.x, ground.y + HEIGHT, look.z);
        }
        Vec3 way = goal.subtract(load.position());
        Targets.push(load, way.normalize().scale(Math.min(time > LIFT_TICKS ? SPEED : 0.4, way.length())));
        load.fallDistance = 0;
        setPos(load.position().add(load.getDeltaMovement()).add(0, load.getBbHeight(), 0));
        if (time > LIFT_TICKS + CARRY_TICKS || time > LIFT_TICKS + 4 && way.length() < 0.8) {
            releasedAt = tickCount;
            Targets.push(load, new Vec3(0, -0.4, 0));
            level().playSound(null, blockPosition(), ModSounds.RUST_CLANK.get(), SoundSource.PLAYERS, 1.2f, 1);
        }
    }

    private void watchFall(ServerPlayer owner) {
        load.fallDistance = 0;
        if (load.onGround() && tickCount - releasedAt > 1 || tickCount - releasedAt > FALL_LIMIT) {
            crash(owner);
        }
    }

    private void crash(ServerPlayer owner) {
        load.invulnerableTime = 0;
        Targets.hurt(owner, this, load, damage);
        load.addEffect(new MobEffectInstance(ModEffects.STAGGER, STAGGER_TICKS), owner);
        RingOptions.send((ServerLevel) level(), load.position(), 0xC87A44, 2.5f);
        for (LivingEntity other : Targets.enemiesAround(owner, load.position(), 2.2, 1.5)) {
            if (other != load) {
                Targets.hurt(owner, this, other, damage * 0.5f);
            }
        }
        level().playSound(null, load.blockPosition(), ModSounds.RUST_BEAM.get(), SoundSource.PLAYERS, 1.2f, 1.2f);
        finish(owner);
    }

    private void finish(ServerPlayer owner) {
        doneAt = tickCount;
        load = null;
        Scrap.salvage(owner, position(), 0.4);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4, CHAIN + 2, 4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
