package com.illia.bellwardens.entity.unheard;

import java.util.EnumSet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Кінь із каруселі. Не вміє бігти прямо: ходить довкола колами й раз на кілька кіл проноситься крізь середину. */
public final class CarouselHorseEntity extends DashingUnheard {
    private static final double ORBIT = 6;

    public CarouselHorseEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.CAROUSEL_HORSE);
    }

    @Override
    protected int windup() {
        return 14;
    }

    @Override
    protected int duration() {
        return 16;
    }

    @Override
    protected int cooldown() {
        return 70 + random.nextInt(40);
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return onGround() && distanceTo(target) < 9;
    }

    @Override
    protected void registerMovement() {
        goalSelector.addGoal(2, new Orbit());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        aim(target);
    }

    @Override
    protected void release(LivingEntity target) {
        aim(target);
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        dash(0.95, 1.4, 0.4);
    }

    /** Коло радіусом шість блоків довкола цілі. */
    private final class Orbit extends Goal {
        private Orbit() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            Vec3 from = position().subtract(target.position());
            double angle = Math.atan2(from.z, from.x) + 0.6;
            Vec3 spot = target.position().add(Math.cos(angle) * ORBIT, 0, Math.sin(angle) * ORBIT);
            if (distanceTo(target) > ORBIT * 2) {
                getNavigation().moveTo(target, 1.1);
            } else {
                getNavigation().stop();
                getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.15);
            }
        }
    }
}
