package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.ability.Targets;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Паперовий змій. Кружляє високо, пірнає й підкидає того, кого зачепив. */
public final class KiteEntity extends FlyingUnheard {
    private boolean caught;

    public KiteEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.KITE);
    }

    @Override
    protected int windup() {
        return 16;
    }

    @Override
    protected int duration() {
        return 14;
    }

    @Override
    protected int cooldown() {
        return 60;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 16;
    }

    @Override
    protected Vec3 hover(LivingEntity target) {
        double angle = tickCount * 0.05 + getId();
        return target.position().add(Math.cos(angle) * 5, 5.5, Math.sin(angle) * 5);
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        setDeltaMovement(getDeltaMovement().scale(0.8).add(0, 0.03, 0));
    }

    @Override
    protected void release(LivingEntity target) {
        caught = false;
        Vec3 way = target.getBoundingBox().getCenter().subtract(position()).normalize();
        setDeltaMovement(way.scale(0.95));
        setGauge(1);
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        // Пірнає по прямій: змінити напрям у повітрі змій не вміє.
        setDeltaMovement(getDeltaMovement().scale(1.06));
        for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4), this::isFoe)) {
            if (!caught && strike(foe, 1)) {
                caught = true;
                Targets.push(foe, new Vec3(0, 0.85, 0));
            }
        }
    }

    @Override
    protected void end() {
        setGauge(0);
        setDeltaMovement(getDeltaMovement().x * 0.4, 0.5, getDeltaMovement().z * 0.4);
    }
}
