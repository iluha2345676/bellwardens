package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Глухий кут: коло ватяних ковдр. Ворожі снаряди падають у ньому на землю, а вибухи гаснуть. */
public final class NookEntity extends AbilityEntity {
    public static final float RADIUS = 4;
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(NookEntity.class, EntityDataSerializers.INT);

    public NookEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static NookEntity create(AbilityContext context) {
        NookEntity nook = new NookEntity(ModEntities.NOOK.get(), context.level());
        nook.init(context);
        nook.entityData.set(LIFE, context.stats().duration());
        ServerPlayer player = context.player();
        nook.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        context.level().playSound(null, player.blockPosition(), ModSounds.VOICELESS_DRAPE.get(), SoundSource.PLAYERS, 1, 1);
        return nook;
    }

    public int life() {
        return entityData.get(LIFE);
    }

    private boolean covers(Vec3 point) {
        return point.subtract(position()).horizontalDistanceSqr() < RADIUS * RADIUS && Math.abs(point.y - getY() - 1.5) < 3.5;
    }

    /** Вибух, що почався в глухому куті, лише здіймає ковдри. */
    public static boolean absorb(ServerLevel level, Vec3 center) {
        for (NookEntity nook : level.getEntitiesOfClass(NookEntity.class, new AABB(center, center).inflate(RADIUS + 1))) {
            if (nook.covers(center)) {
                level.sendParticles(ModParticles.LINT.get(), center.x, center.y, center.z, 60, 1, 0.8, 1, 0.1);
                level.playSound(null, nook.blockPosition(), ModSounds.VOICELESS_WOOL.get(), SoundSource.PLAYERS, 1.4f, 0.6f);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life()) {
            discard();
            return;
        }
        for (Projectile projectile : level().getEntitiesOfClass(Projectile.class, new AABB(position(), position()).inflate(RADIUS, 5, RADIUS))) {
            Entity shooter = projectile.getOwner();
            Vec3 speed = projectile.getDeltaMovement();
            boolean friendly = shooter instanceof LivingEntity living && Targets.isFriend(owner, living);
            // Снаряд рухається рівно вниз і вже нікого не ранить.
            if (!friendly && covers(projectile.position().add(speed)) && speed.horizontalDistanceSqr() > 0.01) {
                projectile.setDeltaMovement(0, -0.12, 0);
                projectile.hurtMarked = true;
                ((ServerLevel) level()).sendParticles(ModParticles.LINT.get(), projectile.getX(), projectile.getY(), projectile.getZ(), 6, 0.1, 0.1, 0.1, 0.02);
                if (!(projectile instanceof AbstractArrow)) {
                    projectile.discard();
                }
            }
        }
        // Ковдри притлумлюють і біль: господар у глухому куті швидше збирає тишу.
        if (tickCount % 10 == 0 && covers(owner.position())) {
            WardenData data = WardenData.get(owner);
            data.setEnergy(data.energy() + 1.5f);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIFE, 100);
    }
}
