package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.StampEntity;
import com.illia.bellwardens.registry.ModEffects;
import java.util.Comparator;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Марки на ворогах: позначений стає адресатом, і листи самі його знаходять. */
public final class Stamps {
    public static final int LIFETIME = 240;
    /** Лист позначеному адресатові б'є сильніше. */
    public static final float ADDRESSED = 1.5f;
    private static final double REACH = 32;

    private Stamps() {}

    public static boolean isStamped(LivingEntity target) {
        return target.hasEffect(ModEffects.STAMPED);
    }

    public static void mark(ServerPlayer owner, LivingEntity target) {
        boolean fresh = !isStamped(target);
        target.addEffect(new MobEffectInstance(ModEffects.STAMPED, LIFETIME, 0, false, false, true), owner);
        if (fresh && target.isAlive()) {
            target.level().addFreshEntity(StampEntity.create(owner, target));
        }
    }

    /** Найближчий позначений ворог або null. */
    public static LivingEntity nearestStamped(ServerPlayer owner, Vec3 from, double range) {
        return Targets.enemiesAround(owner, from, range, range).stream().filter(Stamps::isStamped)
                .min(Comparator.comparingDouble(target -> target.distanceToSqr(from))).orElse(null);
    }

    /** Скільки марок гравця видно поруч. Працює й на клієнті. */
    public static int count(Player player) {
        return player.level().getEntitiesOfClass(StampEntity.class, player.getBoundingBox().inflate(REACH),
                stamp -> stamp.senderId() == player.getId()).size();
    }
}
