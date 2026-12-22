package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rust.Scrap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Стрічка конвеєра. Везе ворогів до валків у кінці, а господаря й друзів просто підганяє. */
public final class ConveyorEntity extends AbilityEntity {
    public static final float LENGTH = 10;
    public static final float HALF_WIDTH = 1.4f;
    /** Швидкість стрічки в блоках за тік. */
    public static final float SPEED = 0.3f;
    private static final int CRUSH_INTERVAL = 12;
    private static final double CLIENT_PUSH = 0.09;

    private int life;

    public ConveyorEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static ConveyorEntity create(AbilityContext context) {
        ConveyorEntity belt = new ConveyorEntity(ModEntities.CONVEYOR.get(), context.level());
        belt.init(context);
        belt.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 spot = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(1.2));
        double ground = Targets.surface(context.level(), spot.x, spot.y, spot.z, 1, 3);
        belt.moveTo(spot.x, Double.isNaN(ground) ? player.getY() : ground, spot.z, player.getYRot(), 0);
        context.level().playSound(null, belt.blockPosition(), ModSounds.RUST_BELT.get(), SoundSource.PLAYERS, 1, 1);
        return belt;
    }

    private Vec3 front() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    /** Місце вздовж стрічки від 0 до LENGTH або -1, якщо істота не на ній. */
    private double place(Entity entity) {
        Vec3 offset = entity.position().subtract(position());
        double along = offset.dot(front());
        double across = offset.dot(front().yRot(Mth.HALF_PI));
        return along >= 0 && along <= LENGTH && Math.abs(across) <= HALF_WIDTH && offset.y > -0.8 && offset.y < 0.9 ? along : -1;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            Scrap.salvage(owner, position().add(front().scale(LENGTH / 2)), 1.5);
            discard();
            return;
        }
        Vec3 middle = position().add(front().scale(LENGTH / 2));
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(middle, middle).inflate(LENGTH / 2 + 1, 2, LENGTH / 2 + 1), Entity::isAlive)) {
            double along = place(target);
            if (along < 0) {
                continue;
            }
            boolean foe = Targets.canHurt(owner, target);
            if (foe && along > LENGTH - 1.2) {
                if (tickCount % CRUSH_INTERVAL == 0) {
                    Targets.hurt(owner, this, target, damage);
                    Targets.push(target, front().scale(0.55).add(0, 0.35, 0));
                    level().playSound(null, target.blockPosition(), ModSounds.RUST_CLANK.get(), SoundSource.PLAYERS, 1, 0.9f);
                }
            } else if (!(target instanceof Player)) {
                Vec3 speed = target.getDeltaMovement();
                target.setDeltaMovement(front().scale(SPEED).add(speed.x * 0.2, speed.y, speed.z * 0.2));
                target.hasImpulse = true;
            }
        }
    }

    /** Рух гравця рахує його власний клієнт, тому й підштовхувати його треба там: так стрічка їде без ривків. */
    @Override
    protected void clientTick() {
        for (Player player : level().players()) {
            if (player.isLocalPlayer() && player.onGround() && !player.getAbilities().flying && place(player) >= 0) {
                player.setDeltaMovement(player.getDeltaMovement().add(front().scale(CLIENT_PUSH)));
            }
        }
        if (tickCount % 4 == 0) {
            Vec3 end = position().add(front().scale(LENGTH));
            level().addParticle(ParticleTypes.SMOKE, end.x, end.y + 0.8, end.z, 0, 0.03, 0);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(LENGTH);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
