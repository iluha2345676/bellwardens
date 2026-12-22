package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Інеєва зброя: влучання студить ворога, а кроки інеяра домальовують візерунок. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class RimeEvents {
    private static final int STEP_TICKS = 8;

    private RimeEvents() {}

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getDirectEntity() instanceof ServerPlayer player
                && event.getEntity() != player && !Targets.isAbility(event.getSource()) && player.hasEffect(ModEffects.HOARFROST)) {
            Frost.chill(player, event.getEntity());
            Frost.draw(player, event.getEntity().position(), player.getYRot());
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % STEP_TICKS == 0 && player.onGround()
                && player.hasEffect(ModEffects.HOARFROST)) {
            Frost.draw(player, player.position(), player.getYRot());
        }
    }
}
