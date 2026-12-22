package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clay.ClayWork;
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

/** Гончарний круг у землі: розкручується, несе ворогів по спіралі до середини, а наприкінці розкидає їх. */
public final class PottersWheelEntity extends AbilityEntity {
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(PottersWheelEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE =
            SynchedEntityData.defineId(PottersWheelEntity.class, EntityDataSerializers.INT);
    private static final double RANGE = 16;
    private static final double TURN = 0.34;
    private static final int GRIND_INTERVAL = 15;

    public PottersWheelEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static PottersWheelEntity create(AbilityContext context) {
        PottersWheelEntity wheel = new PottersWheelEntity(ModEntities.POTTERS_WHEEL.get(), context.level());
        wheel.init(context);
        wheel.entityData.set(RADIUS, context.radius());
        wheel.entityData.set(LIFE, context.stats().duration());
        wheel.setPos(Targets.aimedGround(context.player(), RANGE));
        context.level().playSound(null, wheel.blockPosition(), ModSounds.CLAY_WHEEL.get(), SoundSource.PLAYERS, 1.2f, 1);
        return wheel;
    }

    public float radius(float partialTick) {
        float age = tickCount + partialTick;
        return entityData.get(RADIUS) * Mth.clamp(Math.min(age, entityData.get(LIFE) - age) / 8, 0, 1);
    }

    /** Кут, на який круг уже обернувся: він розганяється протягом першої секунди. */
    public float angle(float partialTick) {
        float age = tickCount + partialTick;
        return age < 20 ? age * age / 40 * 0.3f : (age - 10) * 0.3f;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        boolean last = tickCount >= entityData.get(LIFE);
        for (LivingEntity target : Targets.enemiesAround(owner, position(), entityData.get(RADIUS), 2)) {
            Vec3 out = target.position().subtract(position()).multiply(1, 0, 1);
            double distance = out.length();
            Vec3 away = distance < 0.05 ? new Vec3(1, 0, 0) : out.scale(1 / distance);
            if (last) {
                Targets.push(target, away.scale(0.7).add(0, 0.35, 0));
                continue;
            }
            // Той самий напрямок, у якому обертається малюнок.
            Vec3 along = new Vec3(-away.z, 0, away.x);
            Targets.push(target, along.scale(TURN * Math.min(1, distance / 1.5)).add(away.scale(-0.1 * Math.min(1, distance)))
                    .add(0, Math.min(0, target.getDeltaMovement().y), 0));
            if (tickCount % GRIND_INTERVAL == 0) {
                target.invulnerableTime = 0;
                Targets.hurt(owner, this, target, damage);
                ClayWork.smear(target, 1);
            }
        }
        if (last) {
            ClayWork.splatter(owner, (ServerLevel) level(), position().add(0, 0.4, 0), entityData.get(RADIUS));
            discard();
        }
    }

    @Override
    protected void clientTick() {
        double angle = random.nextDouble() * Mth.TWO_PI;
        double distance = Math.sqrt(random.nextDouble()) * radius(0);
        level().addParticle(ModParticles.CLAY.get(), getX() + Math.cos(angle) * distance, getY() + 0.15,
                getZ() + Math.sin(angle) * distance, -Math.sin(angle) * 0.2, 0.08, Math.cos(angle) * 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 4f);
        builder.define(LIFE, 80);
    }
}
