package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clock.ClockWork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Шестерня. Котиться землею, підіймається на сходинку заввишки в блок і відскакує від стін. */
public final class GearEntity extends AbilityEntity implements ClockWork {
    public static final float RADIUS = 0.75f;
    private static final double SPEED = 0.5;
    private static final double GRAVITY = 0.08;
    private static final double STEP = 1.05;
    private static final int REPEAT_TICKS = 12;

    /** Коли кого востаннє зачепила. */
    private final Map<UUID, Integer> struck = new HashMap<>();
    private int life;
    private double fall;

    public GearEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static GearEntity create(AbilityContext context, int life) {
        GearEntity gear = new GearEntity(ModEntities.GEAR.get(), context.level());
        gear.init(context);
        gear.life = life;
        ServerPlayer player = context.player();
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 start = player.position().add(0, 0.1, 0);
        // Біля самої стіни шестерня стартує з місця гравця, а не з каменю.
        if (gear.isFree(start.add(way.scale(0.9)))) {
            start = start.add(way.scale(0.9));
        }
        gear.moveTo(start.x, start.y, start.z, player.getYRot(), 0);
        gear.setDeltaMovement(way.scale(SPEED));
        context.level().playSound(null, player.blockPosition(), ModSounds.CLOCK_GEAR.get(), SoundSource.PLAYERS, 1, 1);
        return gear;
    }

    @Override
    public void rewind(int ticks) {
        life += ticks;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            burst();
            return;
        }
        roll();
        for (LivingEntity target : Targets.enemiesAround(owner, position().add(0, RADIUS, 0), 1.15, 1.6)) {
            Integer last = struck.get(target.getUUID());
            if (last == null || tickCount - last >= REPEAT_TICKS) {
                struck.put(target.getUUID(), tickCount);
                Targets.hurt(owner, this, target, damage);
                Targets.push(target, getDeltaMovement().normalize().scale(0.45).add(0, 0.3, 0));
                level().playSound(null, blockPosition(), ModSounds.CLOCK_TICK.get(), SoundSource.PLAYERS, 1, 0.7f);
            }
        }
    }

    /** Кожна вісь перевіряється окремо, тому від кута шестерня відскакує в обидва боки. */
    private void roll() {
        Vec3 speed = getDeltaMovement();
        double x = speed.x;
        double z = speed.z;
        double lift = 0;
        if (!isFree(position().add(x, 0, z))) {
            if (isFree(position().add(x, STEP, z)) && isFree(position().add(0, STEP, 0))) {
                lift = STEP;
            } else {
                boolean sideways = isFree(position().add(x, 0, 0));
                boolean forward = isFree(position().add(0, 0, z));
                if (!sideways || !forward) {
                    x = sideways ? x : -x;
                    z = forward ? z : -z;
                } else {
                    x = -x;
                    z = -z;
                }
                level().playSound(null, blockPosition(), ModSounds.CLOCK_TICK.get(), SoundSource.PLAYERS, 0.8f, 1.3f);
            }
        }
        Vec3 next = position().add(x, lift, z);
        if (!isFree(next)) {
            next = position();
        }
        fall = Math.min(0.9, fall + GRAVITY);
        double ground = Targets.surface(level(), next.x, next.y, next.z, 0, 3);
        double y = Double.isNaN(ground) || ground > next.y + 0.01 ? next.y - fall : Math.max(ground, next.y - fall);
        if (!Double.isNaN(ground) && y <= ground + 0.001) {
            fall = 0;
        }
        if (isFree(new Vec3(next.x, y, next.z))) {
            next = new Vec3(next.x, y, next.z);
        } else {
            fall = 0;
        }
        setPos(next);
        setDeltaMovement(x, 0, z);
        setYRot((float) Math.toDegrees(-Mth.atan2(x, z)));
    }

    private boolean isFree(Vec3 at) {
        return level().noBlockCollision(this, new AABB(at.x - 0.35, at.y + 0.02, at.z - 0.35, at.x + 0.35, at.y + 1.4, at.z + 0.35));
    }

    private void burst() {
        ((ServerLevel) level()).sendParticles(ModParticles.COG.get(), getX(), getY() + RADIUS, getZ(), 14, 0.3, 0.3, 0.3, 0.12);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
