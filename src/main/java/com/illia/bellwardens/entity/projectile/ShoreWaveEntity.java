package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.HashSet;
import java.util.Set;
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

/** Вал води. Котиться поверхнею, піднімається на один блок, розбивається об стіну. */
public final class ShoreWaveEntity extends AbilityEntity {
    private static final EntityDataAccessor<Float> WIDTH =
            SynchedEntityData.defineId(ShoreWaveEntity.class, EntityDataSerializers.FLOAT);
    private static final double SPEED = 0.6;
    private static final double THICKNESS = 1.3;

    private final Set<Integer> struck = new HashSet<>();
    private int life;

    public ShoreWaveEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static ShoreWaveEntity create(AbilityContext context) {
        ShoreWaveEntity wave = new ShoreWaveEntity(ModEntities.SHORE_WAVE.get(), context.level());
        wave.init(context);
        wave.life = context.stats().duration();
        wave.entityData.set(WIDTH, context.radius() * 2);
        ServerPlayer player = context.player();
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 start = player.position().add(forward.scale(1.5));
        double ground = Targets.surface(context.level(), start.x, start.y, start.z, 1, 4);
        wave.moveTo(start.x, Double.isNaN(ground) ? start.y : ground, start.z, player.getYRot(), 0);
        context.level().playSound(null, player.blockPosition(), ModSounds.TIDE_WAVE.get(), SoundSource.PLAYERS, 1, 1);
        return wave;
    }

    public float width() {
        return entityData.get(WIDTH);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        Vec3 next = position().add(forward.scale(SPEED));
        double ground = Targets.surface(level(), next.x, next.y, next.z, 1, 3);
        if (tickCount > life || Double.isNaN(ground)) {
            burst();
            return;
        }
        setPos(next.x, Mth.approach((float) getY(), (float) ground, 0.6f), next.z);
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        double half = width() / 2;
        for (LivingEntity target : Targets.enemiesAround(owner, position(), half + THICKNESS, 2.2)) {
            Vec3 offset = target.position().subtract(position());
            if (Math.abs(offset.dot(forward)) > THICKNESS || Math.abs(offset.dot(side)) > half) {
                continue;
            }
            if (struck.add(target.getId())) {
                Targets.hurt(owner, this, target, damage);
            }
            target.clearFire();
            Targets.push(target, forward.scale(SPEED * 1.05).add(0, 0.08, 0));
        }
        if (tickCount % 2 == 0) {
            ((ServerLevel) level()).sendParticles(ModParticles.FOAM.get(), getX(), getY() + 1.4, getZ(),
                    4, Math.abs(side.x) * half * 0.6, 0.2, Math.abs(side.z) * half * 0.6, 0.06);
        }
    }

    private void burst() {
        ((ServerLevel) level()).sendParticles(ModParticles.FOAM.get(), getX(), getY() + 0.8, getZ(),
                40, width() * 0.25, 0.5, width() * 0.25, 0.2);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WIDTH, 5f);
    }
}
