package com.illia.bellwardens.client.boss;

import com.illia.bellwardens.entity.boss.GreatPromise;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Знаходить боса, з яким зараз б'ється гравець, і веде для нього смугу здоров'я, напис і музику. */
public final class ClientBoss {
    private static final double RANGE = 64;
    private static GreatPromise nearest;
    private static UUID greeted;
    /** Здоров'я, яке смуга показує білим слідом: воно наздоганяє справжнє. */
    private static float trail = 1;

    private ClientBoss() {}

    /** Найближчий бос або null. */
    public static GreatPromise nearest() {
        return nearest;
    }

    static float trail() {
        return trail;
    }

    public static void tick(Minecraft minecraft) {
        GreatPromise found = minecraft.level.getEntitiesOfClass(GreatPromise.class, minecraft.player.getBoundingBox().inflate(RANGE), boss -> !boss.isRemoved())
                .stream().min(Comparator.comparingDouble(minecraft.player::distanceToSqr)).orElse(null);
        if (found != null) {
            float share = found.getHealth() / found.getMaxHealth();
            trail = nearest == null || trail < share ? share : Mth.lerp(0.06f, trail, share);
            if (found.chapter() == 1 && found.isGathering() && !found.getUUID().equals(greeted)) {
                greeted = found.getUUID();
                BossTitle.showName(found.kind());
            }
        }
        nearest = found;
        BossMusic.tick(minecraft);
    }

    public static void clear() {
        nearest = null;
        greeted = null;
    }
}
