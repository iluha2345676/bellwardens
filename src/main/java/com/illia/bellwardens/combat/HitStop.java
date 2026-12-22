package com.illia.bellwardens.combat;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.network.HitStopPayload;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Зупинка від удару: вражена істота завмирає на кілька тіків і на сервері, і на екрані. Гравців вона не спиняє. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class HitStop {
    /** Скільки тіків ще стояти. Сутності порівнюються за номером, а в одиночній грі він спільний, тому сторони мають окремі мапи. */
    private static final Map<Entity, Integer> SERVER = new WeakHashMap<>();
    private static final Map<Entity, Integer> CLIENT = new WeakHashMap<>();

    private HitStop() {}

    static void apply(LivingEntity target, int ticks) {
        if (ServerConfig.HIT_STOP.get() && !(target instanceof Player) && target.isAlive()) {
            freeze(target, ticks);
            PacketDistributor.sendToPlayersTrackingEntity(target, new HitStopPayload(target.getId(), ticks));
        }
    }

    public static void freeze(Entity entity, int ticks) {
        side(entity).put(entity, ticks);
    }

    private static Map<Entity, Integer> side(Entity entity) {
        return entity.level().isClientSide() ? CLIENT : SERVER;
    }

    public static boolean isFrozen(Entity entity) {
        return side(entity).containsKey(entity);
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Pre event) {
        Map<Entity, Integer> frozen = side(event.getEntity());
        if (frozen.isEmpty()) {
            return;
        }
        Integer left = frozen.get(event.getEntity());
        if (left != null) {
            event.setCanceled(true);
            if (left <= 1) {
                frozen.remove(event.getEntity());
            } else {
                frozen.put(event.getEntity(), left - 1);
            }
        }
    }
}
