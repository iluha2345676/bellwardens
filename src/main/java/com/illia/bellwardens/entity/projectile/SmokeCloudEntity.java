package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Дим із димаря. Повзе вперед, розростається й присипляє ворогів: вони забувають, на кого полювали. */
public final class SmokeCloudEntity extends AbilityEntity {
    private static final int GROW_TICKS = 20;
    private static final int EFFECT_TICKS = 40;
    private static final double DRIFT = 0.22;

    private float radius;
    private int life;

    public SmokeCloudEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static SmokeCloudEntity create(AbilityContext context) {
        SmokeCloudEntity cloud = new SmokeCloudEntity(ModEntities.SMOKE_CLOUD.get(), context.level());
        cloud.init(context);
        cloud.radius = context.radius();
        cloud.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
        cloud.setPos(player.position().add(way.scale(1.5)));
        cloud.setDeltaMovement(way.scale(DRIFT));
        context.level().playSound(null, player.blockPosition(), ModSounds.HIVE_SMOKE.get(), SoundSource.PLAYERS, 1, 1);
        return cloud;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            discard();
            return;
        }
        float reach = radius * Math.min(1, 0.35f + 0.65f * tickCount / GROW_TICKS);
        Vec3 next = position().add(getDeltaMovement());
        double ground = Targets.surface(level(), next.x, next.y, next.z, 1, 3);
        if (tickCount < GROW_TICKS * 2 && !Double.isNaN(ground) && Math.abs(ground - getY()) < 1.3) {
            setPos(next.x, ground, next.z);
        }
        ((ServerLevel) level()).sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.7, getZ(), 5, reach * 0.45, 0.4, reach * 0.45, 0.004);
        if (tickCount % 5 != 0) {
            return;
        }
        for (LivingEntity target : Targets.enemiesAround(owner, position(), reach, 3)) {
            target.addEffect(new MobEffectInstance(ModEffects.SMOKED, EFFECT_TICKS, 0, false, false, true), owner);
            if (target instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, EFFECT_TICKS, 0, false, false, true), owner);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
