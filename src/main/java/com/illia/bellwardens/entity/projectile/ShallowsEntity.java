package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Мілина: коло неглибокої води. Кожні пів секунди оновлює ефекти на всіх, хто в ньому стоїть. */
public final class ShallowsEntity extends AbilityEntity {
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ShallowsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE =
            SynchedEntityData.defineId(ShallowsEntity.class, EntityDataSerializers.INT);
    private static final int FADE = 12;
    private static final double HEIGHT = 2.5;

    public ShallowsEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static ShallowsEntity create(AbilityContext context) {
        ShallowsEntity shallows = new ShallowsEntity(ModEntities.SHALLOWS.get(), context.level());
        shallows.init(context);
        shallows.entityData.set(RADIUS, context.radius());
        shallows.entityData.set(LIFE, context.stats().duration());
        ServerPlayer player = context.player();
        double ground = Targets.surface(context.level(), player.getX(), player.getY(), player.getZ(), 0, 6);
        shallows.setPos(player.getX(), Double.isNaN(ground) ? player.getY() : ground, player.getZ());
        context.level().playSound(null, player.blockPosition(), ModSounds.TIDE_SHALLOWS.get(), SoundSource.PLAYERS, 1, 1);
        return shallows;
    }

    /** Поточний радіус: вода розтікається на початку й відходить наприкінці. */
    public float radius(float partialTick) {
        float age = tickCount + partialTick;
        float open = Mth.clamp(Math.min(age, entityData.get(LIFE) - age) / FADE, 0, 1);
        return entityData.get(RADIUS) * Mth.sin(open * Mth.HALF_PI);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > entityData.get(LIFE)) {
            discard();
            return;
        }
        if (tickCount % 10 != 1) {
            return;
        }
        float radius = entityData.get(RADIUS);
        AABB box = new AABB(position(), position()).inflate(radius, HEIGHT, radius);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (target.position().subtract(position()).horizontalDistanceSqr() > radius * radius) {
                continue;
            }
            if (Targets.isFriend(owner, target)) {
                target.clearFire();
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, true, false, true), owner);
            } else if (Targets.canHurt(owner, target)) {
                target.addEffect(new MobEffectInstance(ModEffects.WADING, 20, 0, true, false, true), owner);
            }
        }
    }

    @Override
    protected void clientTick() {
        float radius = radius(0);
        for (int i = 0; i < 2; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double distance = Math.sqrt(random.nextDouble()) * radius;
            level().addParticle(ModParticles.DROPLET.get(), getX() + Math.cos(angle) * distance, getY() + 0.1,
                    getZ() + Math.sin(angle) * distance, 0, 0.03, 0);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 5f);
        builder.define(LIFE, 160);
    }
}
