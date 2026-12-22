package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;

/** Німа хода: клавіша підсилення в Безголосого. Кроки не лунають, далекі вороги гублять слід, перший удар завжди зненацька. */
public final class HushWalk {
    /** Ближче за цю відстань ворог однаково помітить. */
    public static final double NOTICE = 5;
    private static final double FORGET_RADIUS = 24;

    private HushWalk() {}

    public static boolean isActive(Player player) {
        WardenData data = WardenData.get(player);
        return data.isVoiceless() && data.isReinforcing();
    }

    /** Чи може істота помітити гравця, що йде німою ходою. */
    static boolean hides(ServerPlayer player, LivingEntity seeker) {
        return isActive(player) && seeker.distanceToSqr(player) > NOTICE * NOTICE;
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 10 != 0) {
            return;
        }
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FORGET_RADIUS),
                mob -> mob.getTarget() == player && !(mob instanceof BrokenWordEntity) && hides(player, mob))) {
            forget(mob);
        }
    }

    /** Істота губить ціль і всі спогади про неї. */
    static void forget(Mob mob) {
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.getNavigation().stop();
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }
}
