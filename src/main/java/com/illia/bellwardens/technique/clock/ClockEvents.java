package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Накручує пружину годинникаря: кожне влучання зброєю та кожні дві секунди бігу додають виток. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class ClockEvents {
    private static final int RUN_TICKS = 40;

    private ClockEvents() {}

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getDirectEntity() instanceof ServerPlayer player
                && event.getEntity() != player && !Targets.isAbility(event.getSource()) && isClockmaker(player)) {
            Spring.wind(player);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isSprinting() && player.tickCount % RUN_TICKS == 0
                && isClockmaker(player)) {
            Spring.wind(player);
        }
    }

    private static boolean isClockmaker(ServerPlayer player) {
        return WardenData.get(player).attunement() == Attunement.CLOCK;
    }
}
