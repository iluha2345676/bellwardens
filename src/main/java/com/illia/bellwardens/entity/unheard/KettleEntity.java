package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Холодний чайник. У бою нагрівається, а коли закипить, дме парою перед собою. Вода й дощ його студять. */
public final class KettleEntity extends Unheard {
    private static final float BOILING = 100;
    private float heat;

    public KettleEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.KETTLE);
    }

    @Override
    protected int windup() {
        return 24;
    }

    @Override
    protected int duration() {
        return 34;
    }

    @Override
    protected int cooldown() {
        return 20;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return heat >= BOILING && distanceTo(target) < 7;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (phase() == Phase.NONE) {
            float change = isInWaterRainOrBubble() ? -2 : getTarget() != null ? 0.7f : -0.4f;
            heat = Mth.clamp(heat + change, 0, BOILING);
        }
        if (tickCount % 5 == 0) {
            setGauge(heat / BOILING);
            if (heat > 50) {
                particles(ParticleTypes.CLOUD, position().add(0, 1.6, 0), 1, 0.05, 0.02);
            }
        }
    }

    /** Кожен удар розпалює його ще дужче. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() != null) {
            heat = Math.min(BOILING, heat + 8);
        }
        return hurt;
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        if (tick == 1) {
            playSound(ModSounds.UNHEARD_KETTLE_WHISTLE.get(), 1.4f, 1);
        }
    }

    @Override
    protected void release(LivingEntity target) {
        getLookControl().setLookAt(target, 360, 360);
        Vec3 way = target.position().subtract(position());
        setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        Vec3 look = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 spout = position().add(look.scale(0.9)).add(0, 1, 0);
        for (int i = 0; i < 5; i++) {
            Vec3 way = look.yRot((random.nextFloat() - 0.5f) * 0.9f).scale(0.5 + random.nextDouble() * 0.3);
            ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, spout.x, spout.y, spout.z, 0, way.x, 0.02, way.z, 1);
        }
        if (tick % 8 == 1) {
            for (LivingEntity foe : foes(position(), 6.5, 2)) {
                Vec3 way = foe.position().subtract(position()).multiply(1, 0, 1).normalize();
                if (way.dot(look) > 0.75 && hasLineOfSight(foe) && strike(foe, 0.8)) {
                    shove(foe, position(), 0.5, 0.15);
                }
            }
        }
        heat = 0;
    }
}
