package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.glass.Fragile;
import com.illia.bellwardens.technique.glass.Shards;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Шибка в рамі. Чужі снаряди летять від неї назад у стрільця, а з кожним на склі більше тріщин. */
public final class PaneEntity extends AbilityEntity implements Fragile {
    public static final float WIDTH = 3.2f;
    public static final float HEIGHT = 2.8f;
    public static final int STRENGTH = 5;
    private static final EntityDataAccessor<Integer> CRACKS =
            SynchedEntityData.defineId(PaneEntity.class, EntityDataSerializers.INT);
    private static final float SHATTER_RADIUS = 3.5f;

    private int life;

    public PaneEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static PaneEntity create(AbilityContext context) {
        PaneEntity pane = new PaneEntity(ModEntities.PANE.get(), context.level());
        pane.init(context);
        pane.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 spot = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(1.8));
        double ground = Targets.surface(context.level(), spot.x, spot.y, spot.z, 1, 3);
        pane.moveTo(spot.x, Double.isNaN(ground) ? spot.y : ground, spot.z, player.getYRot(), 0);
        context.level().playSound(null, pane.blockPosition(), ModSounds.GLASS_PANE.get(), SoundSource.PLAYERS, 1, 1);
        return pane;
    }

    public int cracks() {
        return entityData.get(CRACKS);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            ((ServerLevel) level()).sendParticles(ModParticles.SHARD.get(), getX(), getY() + 1.3, getZ(), 16, 0.7, 0.8, 0.7, 0.05);
            discard();
            return;
        }
        Vec3 normal = Vec3.directionFromRotation(0, getYRot());
        Vec3 side = new Vec3(-normal.z, 0, normal.x);
        for (Projectile projectile : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(4))) {
            if (isRemoved()) {
                return;
            }
            Entity shooter = projectile.getOwner();
            if (shooter == owner || shooter instanceof LivingEntity living && Targets.isFriend(owner, living)) {
                continue;
            }
            // Чи перетне снаряд площину скла за найближчий тік.
            Vec3 offset = projectile.position().subtract(position());
            Vec3 speed = projectile.getDeltaMovement();
            double toward = speed.dot(normal);
            double t = toward == 0 ? -1 : -offset.dot(normal) / toward;
            Vec3 hit = offset.add(speed.scale(t));
            if (t >= -0.2 && t <= 1.2 && Math.abs(hit.dot(side)) <= WIDTH / 2 && hit.y >= -0.2 && hit.y <= HEIGHT) {
                reflect(owner, projectile, shooter, speed.length());
            }
        }
    }

    private void reflect(ServerPlayer owner, Projectile projectile, Entity shooter, double speed) {
        Vec3 back = shooter == null ? projectile.getDeltaMovement().scale(-1)
                : shooter.getEyePosition().subtract(projectile.position());
        projectile.setOwner(owner);
        projectile.shoot(back.x, back.y, back.z, (float) Math.max(speed, 1.2), 0);
        projectile.hasImpulse = true;
        projectile.hurtMarked = true;
        entityData.set(CRACKS, cracks() + 1);
        level().playSound(null, blockPosition(), ModSounds.GLASS_PANE.get(), SoundSource.PLAYERS, 1, 1.2f + cracks() * 0.1f);
        if (cracks() >= STRENGTH) {
            shatter(owner);
        }
    }

    @Override
    public boolean belongsTo(ServerPlayer player) {
        return owner() == player;
    }

    @Override
    public void shatter(ServerPlayer owner) {
        Shards.burst(owner, this, position().add(0, 1.3, 0), SHATTER_RADIUS, damage);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CRACKS, 0);
    }
}
