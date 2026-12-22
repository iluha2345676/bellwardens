package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.technique.glass.Shards;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Одна скалка. Влучивши в блок, стирчить у ньому кілька секунд і ранить того, хто на неї наступить. */
public final class ShardEntity extends AbilityEntity {
    private static final EntityDataAccessor<Boolean> STUCK =
            SynchedEntityData.defineId(ShardEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 1.25;
    private static final double GRAVITY = 0.025;

    private int flight;
    private int stuckTicks;

    public ShardEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** Скалка летить туди, куди дивиться гравець, з відхиленням на кут fan. */
    public static ShardEntity create(AbilityContext context, float fan) {
        ShardEntity shard = new ShardEntity(ModEntities.SHARD.get(), context.level());
        shard.init(context);
        shard.flight = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 look = Vec3.directionFromRotation(player.getXRot(), player.getYRot() + fan);
        Vec3 start = player.getEyePosition().add(look.scale(0.5)).add(0, -0.35, 0);
        shard.moveTo(start.x, start.y, start.z, player.getYRot() + fan, player.getXRot());
        shard.setDeltaMovement(look.scale(SPEED));
        return shard;
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (isStuck()) {
            lie(owner);
        } else {
            fly(owner);
        }
    }

    private void fly(ServerPlayer owner) {
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, from, end,
                getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.6),
                e -> e instanceof LivingEntity living && Targets.canHurt(owner, living));
        if (entity != null) {
            pierce(owner, (LivingEntity) entity.getEntity());
        } else if (block.getType() != HitResult.Type.MISS) {
            // Кінчик ховається в блоці, решта стирчить назовні.
            setPos(end.subtract(getDeltaMovement().normalize().scale(0.12)));
            setDeltaMovement(Vec3.ZERO);
            entityData.set(STUCK, true);
        } else if (tickCount > flight) {
            crumble();
        } else {
            setPos(to);
            setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        }
    }

    private void lie(ServerPlayer owner) {
        if (++stuckTicks > flight * 6) {
            crumble();
        } else if (stuckTicks % 4 == 0) {
            Targets.enemiesAround(owner, position(), 0.7, 1).stream().findFirst().ifPresent(target -> pierce(owner, target));
        }
    }

    private void pierce(ServerPlayer owner, LivingEntity target) {
        // Скалки влучають разом, тому звичайна пауза між ударами тут заважала б.
        target.invulnerableTime = 0;
        Targets.hurt(owner, this, target, damage);
        Shards.add(target, 1);
        crumble();
    }

    private void crumble() {
        ((ServerLevel) level()).sendParticles(ModParticles.SHARD.get(), getX(), getY(), getZ(), 5, 0.1, 0.1, 0.1, 0.12);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STUCK, false);
    }
}
