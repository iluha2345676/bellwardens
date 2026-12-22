package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.entity.projectile.AbilityEntity;
import net.minecraft.world.entity.player.Player;

/** Натяг: кожна напнута мотузка вузляра додає сили решті. */
public final class Tension {
    public static final int MAX = 4;
    private static final float PER_ROPE = 0.08f;
    private static final double REACH = 32;

    private Tension() {}

    /** Скільки мотузок гравця напнуто поруч, не більше за MAX. */
    public static int ropes(Player player) {
        int count = player.level().getEntitiesOfClass(AbilityEntity.class, player.getBoundingBox().inflate(REACH),
                entity -> entity instanceof Rope rope && rope.holderId() == player.getId()).size();
        return Math.min(MAX, count);
    }

    static float power(Player player) {
        return 1 + PER_ROPE * ropes(player);
    }
}
