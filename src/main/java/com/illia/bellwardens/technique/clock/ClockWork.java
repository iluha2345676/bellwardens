package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.entity.projectile.AbilityEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Механізм годинникаря, який можна підзавести, щоб він працював довше. */
public interface ClockWork {
    void rewind(int ticks);

    /** Підзаводить усі механізми гравця поруч із точкою. Повертає, скільки їх було. */
    static int rewindAll(ServerPlayer owner, Vec3 center, double radius, int ticks) {
        int count = 0;
        for (AbilityEntity entity : owner.level().getEntitiesOfClass(AbilityEntity.class, new AABB(center, center).inflate(radius))) {
            if (entity instanceof ClockWork work && entity.isOwnedBy(owner)) {
                work.rewind(ticks);
                count++;
            }
        }
        return count;
    }
}
