package com.illia.bellwardens.expanse;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.registry.ModAttachments;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Переносить істот до обширу й назад. */
final class ExpanseTravel {
    private ExpanseTravel() {}

    /** Забирає істоту на ділянку, зберігаючи її місце відносно origin. Повертає істоту вже в новому вимірі або null. */
    static Entity bringIn(LivingEntity entity, Vec3 origin, ServerLevel expanse, BlockPos center) {
        Vec3 offset = entity.position().subtract(origin);
        double x = center.getX() + 0.5 + offset.x;
        double z = center.getZ() + 0.5 + offset.z;
        double ground = Targets.surface(expanse, x, ExpanseDimension.FLOOR + 6, z, 0, 14);
        Vec3 target = new Vec3(x, Double.isNaN(ground) ? ExpanseDimension.FLOOR + 3 : ground, z);
        UUID victim = entity instanceof Mob mob && mob.getTarget() != null ? mob.getTarget().getUUID() : null;
        entity.setData(ModAttachments.RETURN_POINT, ReturnPoint.of(entity));
        entity.unRide();
        entity.fallDistance = 0;
        Entity moved = entity.changeDimension(new DimensionTransition(expanse, target, Vec3.ZERO,
                entity.getYRot(), entity.getXRot(), DimensionTransition.DO_NOTHING));
        if (moved == null) {
            entity.removeData(ModAttachments.RETURN_POINT);
        } else if (victim != null && moved instanceof Mob mob
                && expanse.getServer().getPlayerList().getPlayer(victim) instanceof ServerPlayer player) {
            mob.setTarget(player);
        }
        return moved;
    }

    /** Повертає істоту туди, звідки її забрали. Якщо місце невідоме, відправляє до fallback. */
    static void sendHome(Entity entity, ServerLevel fallbackLevel, Vec3 fallback) {
        ReturnPoint point = entity.getExistingData(ModAttachments.RETURN_POINT).orElse(null);
        entity.removeData(ModAttachments.RETURN_POINT);
        ServerLevel level = point == null ? null : fallbackLevel.getServer().getLevel(point.dimension());
        entity.fallDistance = 0;
        entity.unRide();
        entity.changeDimension(level == null
                ? new DimensionTransition(fallbackLevel, fallback, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
                        DimensionTransition.PLACE_PORTAL_TICKET)
                : new DimensionTransition(level, point.position(), Vec3.ZERO, point.yaw(), point.pitch(),
                        DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** Хто вилетів за межу ділянки, того повертає до середини. */
    static void keepInside(ServerLevel level, BlockPos center) {
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, ExpanseDimension.bounds(center).inflate(64, 200, 64))) {
            if (!ExpanseDimension.isInside(center, entity.position()) && !entity.isSpectator()) {
                entity.teleportTo(center.getX() + 0.5, ExpanseDimension.FLOOR + 4, center.getZ() + 0.5);
                entity.fallDistance = 0;
            }
        }
    }

    /** Повертає все живе й кинуте з ділянки. Гравців, що загинули, чекає звичайне відродження. */
    static void empty(ServerLevel expanse, BlockPos center, ServerLevel fallbackLevel, Vec3 fallback) {
        for (Entity entity : expanse.getEntitiesOfClass(Entity.class, ExpanseDimension.bounds(center))) {
            if (entity instanceof AbilityEntity) {
                entity.discard();
            } else if (!(entity instanceof Player) || entity.isAlive()) {
                sendHome(entity, fallbackLevel, fallback);
            }
        }
    }
}
