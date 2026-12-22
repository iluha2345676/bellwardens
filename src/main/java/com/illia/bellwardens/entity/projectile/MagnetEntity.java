package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rust.Metal;
import com.illia.bellwardens.technique.rust.Scrap;
import java.util.Comparator;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Червона підкова-магніт. Б'є першого, у кого влучить, застрягає там і тягне до себе метал, а розкидані речі до господаря. */
public final class MagnetEntity extends AbilityEntity {
    private static final double SPEED = 1.1;
    private static final double PULL = 0.16;
    private static final double TOUCH = 1.3;
    private static final int FLIGHT_TICKS = 18;
    private static final int CLASH_INTERVAL = 20;
    private static final int RUST_TICKS = 120;
    private static final EntityDataAccessor<Boolean> SETTLED = SynchedEntityData.defineId(MagnetEntity.class, EntityDataSerializers.BOOLEAN);

    private double radius;
    private int life;
    private int settledAt;

    public MagnetEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static MagnetEntity create(AbilityContext context) {
        MagnetEntity magnet = new MagnetEntity(ModEntities.MAGNET.get(), context.level());
        magnet.init(context);
        magnet.radius = context.radius();
        magnet.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 from = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.3, 0);
        magnet.moveTo(from.x, from.y, from.z, player.getYRot(), 0);
        magnet.setDeltaMovement(player.getLookAngle().scale(SPEED));
        context.level().playSound(null, player.blockPosition(), ModSounds.RUST_MAGNET.get(), SoundSource.PLAYERS, 1, 1);
        return magnet;
    }

    public boolean isSettled() {
        return entityData.get(SETTLED);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (!isSettled()) {
            fly(owner);
        } else if (tickCount - settledAt > life) {
            Scrap.salvage(owner, position(), 0.4);
            discard();
        } else {
            attract(owner);
        }
    }

    private void fly(ServerPlayer owner) {
        Vec3 next = position().add(getDeltaMovement());
        HitResult wall = level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        AABB path = new AABB(position(), next).inflate(0.5);
        LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, path, entity -> Targets.canHurt(owner, entity))
                .stream().min(Comparator.comparingDouble(entity -> entity.distanceToSqr(this))).orElse(null);
        if (target != null) {
            Targets.hurt(owner, this, target, damage);
            // Іржавий пил липне до влученого, тож магніт притягне навіть того, хто без броні.
            Metal.corrode(owner, target, RUST_TICKS);
            settle(target.position().add(0, 0.5, 0));
        } else if (wall.getType() != HitResult.Type.MISS) {
            settle(wall.getLocation().subtract(getDeltaMovement().normalize().scale(0.4)));
        } else if (tickCount > FLIGHT_TICKS) {
            settle(next);
        } else {
            setPos(next);
        }
    }

    private void settle(Vec3 spot) {
        double ground = Targets.surface(level(), spot.x, spot.y, spot.z, 0, 12);
        setPos(spot.x, Double.isNaN(ground) ? spot.y : Math.min(spot.y, ground + 0.7), spot.z);
        setDeltaMovement(Vec3.ZERO);
        settledAt = tickCount;
        entityData.set(SETTLED, true);
        level().playSound(null, blockPosition(), ModSounds.RUST_CLANK.get(), SoundSource.PLAYERS, 1.2f, 0.8f);
    }

    private void attract(ServerPlayer owner) {
        for (LivingEntity target : Targets.enemiesAround(owner, position(), radius, 4)) {
            if (!Metal.isMetal(target)) {
                continue;
            }
            Vec3 way = position().subtract(target.position()).multiply(1, 0, 1);
            if (way.length() > TOUCH) {
                Vec3 speed = target.getDeltaMovement();
                Targets.push(target, new Vec3(way.x, 0, way.z).normalize().scale(PULL * 1.6).add(speed.x * 0.3, speed.y, speed.z * 0.3));
            } else if ((tickCount - settledAt) % CLASH_INTERVAL == 0) {
                Targets.hurt(owner, this, target, damage * 0.4f);
                level().playSound(null, blockPosition(), ModSounds.RUST_CLANK.get(), SoundSource.PLAYERS, 0.8f, 1.1f);
            }
        }
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, new AABB(position(), position()).inflate(radius))) {
            Vec3 way = owner.position().add(0, 0.5, 0).subtract(item.position());
            item.setDeltaMovement(way.normalize().scale(Math.min(0.5, way.length())).add(0, 0.06, 0));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SETTLED, false);
    }
}
