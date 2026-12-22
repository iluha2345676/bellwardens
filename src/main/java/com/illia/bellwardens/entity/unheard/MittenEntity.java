package com.illia.bellwardens.entity.unheard;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Загублена рукавичка. Стрибає на ногу й тримається, поки її не вдарять. */
public final class MittenEntity extends Unheard {
    private boolean holding;

    public MittenEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.MITTEN);
    }

    @Override
    protected int windup() {
        return 10;
    }

    @Override
    protected int duration() {
        return 60;
    }

    @Override
    protected int cooldown() {
        return 90;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 5;
    }

    @Override
    protected void release(LivingEntity target) {
        Vec3 way = target.position().subtract(position());
        setDeltaMovement(way.x * 0.22, 0.42, way.z * 0.22);
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        if (target == null) {
            return;
        }
        if (!holding && tick < 16 && getBoundingBox().inflate(0.3).intersects(target.getBoundingBox())) {
            holding = strike(target, 1);
        }
        if (holding && tick % 5 == 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 2, false, false, true), this);
        }
        if (holding) {
            Vec3 side = Vec3.directionFromRotation(0, target.yBodyRot).scale(0.35);
            setPos(target.getX() + side.x, target.getY(), target.getZ() + side.z);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    protected void end() {
        holding = false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        holding = false;
        return super.hurt(source, amount);
    }
}
