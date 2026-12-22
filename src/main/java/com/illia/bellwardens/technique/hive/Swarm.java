package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.entity.projectile.SwarmEntity;
import net.minecraft.world.entity.player.Player;

/** Рій: до шести бджіл зі світла, що літають навколо пасічника. Здібності витрачають їх, а біля квітів вони повертаються швидше. */
public final class Swarm {
    public static final int MAX = 6;
    /** З порожнім вуликом здібності слабші, з повним сильніші. */
    private static final float EMPTY_POWER = 0.85f;
    private static final float PER_BEE = 0.05f;

    private Swarm() {}

    /** Рій гравця або null. Працює й на клієнті. */
    public static SwarmEntity of(Player player) {
        for (SwarmEntity swarm : player.level().getEntitiesOfClass(SwarmEntity.class, player.getBoundingBox().inflate(8))) {
            if (swarm.keeperId() == player.getId() && swarm.isAlive()) {
                return swarm;
            }
        }
        return null;
    }

    public static int count(Player player) {
        SwarmEntity swarm = of(player);
        return swarm == null ? 0 : swarm.bees();
    }

    static float power(Player player) {
        return EMPTY_POWER + PER_BEE * count(player);
    }

    /** Забирає з рою до limit бджіл. Повертає, скільки їх полетіло. */
    public static int send(Player player, int limit) {
        SwarmEntity swarm = of(player);
        if (swarm == null) {
            return 0;
        }
        int sent = Math.min(limit, swarm.bees());
        swarm.add(-sent);
        return sent;
    }

    /** Бджола повернулася додому. */
    public static void welcome(Player player) {
        SwarmEntity swarm = of(player);
        if (swarm != null) {
            swarm.add(1);
        }
    }
}
