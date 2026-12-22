package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModParticles;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Порожня шафа. Стоїть і вдає меблі, доки хтось не підійде. Відчиняється, тягне до себе й випльовує за спиною. */
public final class WardrobeEntity extends Unheard {
    private boolean awake;

    public WardrobeEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.WARDROBE);
    }

    @Override
    protected int windup() {
        return 16;
    }

    @Override
    protected int duration() {
        return 36;
    }

    @Override
    protected int cooldown() {
        return 90;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // Меблі не озираються й не ходять, поки їх не потривожили.
        goalSelector.addGoal(0, new Sleep());
    }

    private final class Sleep extends Goal {
        private Sleep() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP, Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            return !awake;
        }

        @Override
        public void tick() {
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    public boolean isAwake() {
        return awake;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!awake && !isCalm() && tickCount % 5 == 0 && !foes(position(), 4, 2).isEmpty()) {
            wake();
        } else if (awake && getTarget() == null && tickCount % 200 == 0) {
            awake = false;
            setGauge(0);
        }
    }

    private void wake() {
        awake = true;
        setGauge(1);
        rest = 10;
        playSound(SoundEvents.CHEST_OPEN, 1, 0.6f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !awake && !level().isClientSide) {
            wake();
        }
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return awake ? super.getAmbientSound() : null;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 8 && hasLineOfSight(target);
    }

    @Override
    protected void release(LivingEntity target) {}

    @Override
    protected void act(LivingEntity target, int tick) {
        Vec3 look = Vec3.directionFromRotation(0, yBodyRot);
        for (LivingEntity foe : foes(position(), 8, 3)) {
            Vec3 way = position().subtract(foe.position()).multiply(1, 0, 1);
            if (way.normalize().dot(look) > -0.5) {
                continue;
            }
            if (way.length() < 1.7) {
                swallow(foe, look);
                return;
            }
            Targets.push(foe, foe.getDeltaMovement().scale(0.6).add(way.normalize().scale(0.13)));
        }
        Vec3 dust = position().add(look.scale(4)).add(random.nextGaussian(), 1, random.nextGaussian());
        Vec3 way = position().add(0, 1, 0).subtract(dust).scale(0.09);
        ((ServerLevel) level()).sendParticles(ModParticles.LINT.get(), dust.x, dust.y, dust.z, 0, way.x, way.y, way.z, 1);
    }

    private void swallow(LivingEntity foe, Vec3 look) {
        Vec3 behind = position().subtract(look.scale(1.8));
        if (!strike(foe, 1.4)) {
            return;
        }
        foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60), this);
        if (level().noCollision(foe, foe.getBoundingBox().move(behind.subtract(foe.position())))) {
            foe.teleportTo(behind.x, behind.y, behind.z);
        }
        shove(foe, position(), 0.6, 0.3);
        playSound(SoundEvents.CHEST_CLOSE, 1.2f, 0.6f);
    }
}
