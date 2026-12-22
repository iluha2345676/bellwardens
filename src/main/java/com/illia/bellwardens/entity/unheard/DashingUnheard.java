package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.ability.Targets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Нечуті, що кидаються вперед по прямій. Напрям видно ще під час замаху, тож ривок можна обійти збоку. */
abstract class DashingUnheard extends Unheard {
    private final Set<UUID> struck = new HashSet<>();
    private Vec3 heading = Vec3.ZERO;

    protected DashingUnheard(EntityType<? extends Unheard> type, Level level, UnheardKind kind) {
        super(type, level, kind);
    }

    protected void aim(LivingEntity target) {
        heading = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        struck.clear();
    }

    /** Один тік ривка. Повертає true, якщо істота врізалася в стіну. */
    protected boolean dash(double speed, double factor, double lift) {
        setDeltaMovement(heading.x * speed, Math.min(getDeltaMovement().y, 0), heading.z * speed);
        float yaw = (float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.5, 0, 0.5), this::isFoe)) {
            if (struck.add(target.getUUID()) && strike(target, factor)) {
                Targets.push(target, heading.scale(0.8).add(0, lift, 0));
            }
        }
        return horizontalCollision;
    }
}
