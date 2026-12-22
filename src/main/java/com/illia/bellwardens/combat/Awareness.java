package com.illia.bellwardens.combat;

import com.illia.bellwardens.ability.Targets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Хто кого бачить і хто почав перший. Спільне для обітниць і Безголосих. */
public final class Awareness {
    private static final int MEMORY_TICKS = 100;

    private Awareness() {}

    /** Гравець стоїть у цілі за спиною. */
    public static boolean isBehind(Player player, LivingEntity target) {
        Vec3 look = Vec3.directionFromRotation(0, target.getYHeadRot());
        Vec3 way = player.position().subtract(target.position()).multiply(1, 0, 1);
        return way.lengthSqr() > 1.0E-4 && way.normalize().dot(look) < -0.25;
    }

    public static boolean isHunting(LivingEntity target, Player player) {
        return target instanceof Mob mob && mob.getTarget() == player;
    }

    /** Ціль не чекає удару: або гравець за спиною, або вона ще ні на кого не полює і її щойно не били. */
    public static boolean isUnaware(Player player, LivingEntity target) {
        if (isBehind(player, target)) {
            return true;
        }
        return target instanceof Mob mob && mob.getTarget() == null
                && (mob.getLastHurtByMob() != player || mob.tickCount - mob.getLastHurtByMobTimestamp() > MEMORY_TICKS);
    }

    /** Чи напала ціль першою: на гравця, його друзів або вже була з ним у бою. */
    public static boolean hasProvoked(ServerPlayer player, LivingEntity target) {
        return player.getLastHurtByMob() == target || target.getLastHurtByMob() == player
                || target instanceof Mob mob && mob.getTarget() != null && (mob.getTarget() instanceof Player
                || Targets.isFriend(player, mob.getTarget()));
    }
}
