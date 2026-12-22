package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.ability.Targets;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Нечуті, що літають. Вони пливуть повітрям просто до мети й не потребують пошуку шляху. */
abstract class FlyingUnheard extends Unheard {
    protected FlyingUnheard(EntityType<? extends Unheard> type, Level level, UnheardKind kind) {
        super(type, level, kind);
        setNoGravity(true);
    }

    /** Де істота хоче бути, коли не виконує прийому. */
    protected abstract Vec3 hover(LivingEntity target);

    @Override
    protected void registerMovement() {
        goalSelector.addGoal(3, new Hover());
    }

    protected void steer(Vec3 spot, double speed) {
        Vec3 way = spot.subtract(position());
        double distance = way.length();
        Vec3 wanted = distance < 0.2 ? Vec3.ZERO : way.scale(Math.min(speed, distance * 0.3) / distance);
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.18));
        if (wanted.horizontalDistanceSqr() > 1.0E-4) {
            setYRot(Mth.rotLerp(0.3f, getYRot(), (float) (Mth.atan2(wanted.z, wanted.x) * Mth.RAD_TO_DEG) - 90));
            yBodyRot = getYRot();
        }
    }

    private final class Hover extends Goal {
        private Vec3 wander;

        private Hover() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null) {
                wander = null;
                steer(hover(target), 0.32);
                getLookControl().setLookAt(target, 30, 30);
                return;
            }
            if (wander == null || random.nextInt(80) == 0) {
                double x = getX() + random.nextGaussian() * 6;
                double z = getZ() + random.nextGaussian() * 6;
                double ground = Targets.surface(level(), x, getY(), z, 4, 12);
                wander = new Vec3(x, (Double.isNaN(ground) ? getY() : ground) + 1.5 + random.nextDouble() * 2, z);
            }
            steer(wander, 0.12);
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.94));
        }
        calculateEntityAnimation(false);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // Летюча істота не падає.
    }

    @Override
    public boolean onClimbable() {
        return false;
    }
}
