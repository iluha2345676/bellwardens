package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.FrostPatchEntity;
import com.illia.bellwardens.registry.ModEffects;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Візерунок: паморозь, яку інеяр лишає на землі. Що більше її поруч, то сильніші здібності. */
public final class Frost {
    /** Найбільше приростів сили. */
    public static final int MAX = 5;
    /** Стільки паморозі потрібно на один приріст. */
    private static final int PER_STEP = 3;
    private static final float PER_LEVEL = 0.06f;
    private static final double REACH = 20;
    private static final int CHILL_TICKS = 80;
    private static final int DEEPEST_CHILL = 3;
    /** Паморозь ближче за це не лягає вдруге, а лише свіжішає. */
    private static final double SPACING = 1.1;

    private Frost() {}

    public static List<FrostPatchEntity> patches(Player player) {
        return player.level().getEntitiesOfClass(FrostPatchEntity.class, player.getBoundingBox().inflate(REACH),
                patch -> patch.belongsTo(player) && !patch.isShattered());
    }

    /** Скільки приростів дає візерунок. Працює й на клієнті. */
    public static int steps(Player player) {
        return Math.min(MAX, patches(player).size() / PER_STEP);
    }

    static float power(Player player) {
        return 1 + PER_LEVEL * steps(player);
    }

    /** Малює паморозь на землі під точкою. Yaw показує, куди росте листок. */
    public static void draw(ServerPlayer owner, Vec3 spot, float yaw) {
        double ground = Targets.surface(owner.level(), spot.x, spot.y, spot.z, 1, 3);
        if (Double.isNaN(ground)) {
            return;
        }
        Vec3 place = new Vec3(spot.x, ground, spot.z);
        for (FrostPatchEntity patch : owner.level().getEntitiesOfClass(FrostPatchEntity.class, new AABB(place, place).inflate(SPACING))) {
            if (patch.belongsTo(owner) && !patch.isShattered() && patch.position().distanceTo(place) < SPACING) {
                patch.refresh();
                return;
            }
        }
        owner.level().addFreshEntity(FrostPatchEntity.create(owner, place, yaw));
    }

    /** Холод сповільнює дедалі більше, але ніколи не спиняє зовсім. */
    public static void chill(ServerPlayer owner, LivingEntity target) {
        MobEffectInstance chilled = target.getEffect(ModEffects.CHILLED);
        int level = chilled == null ? 0 : Math.min(DEEPEST_CHILL, chilled.getAmplifier() + 1);
        target.addEffect(new MobEffectInstance(ModEffects.CHILLED, CHILL_TICKS, level, false, false, true), owner);
    }
}
