package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Реакції глини на удари: шкаралупа тріскає, а мокра сорочка налипає на того, хто б'є зблизька. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class ClayEvents {
    private ClayEvents() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == victim) {
            return;
        }
        if (victim.hasEffect(ModEffects.BAKED)) {
            event.setAmount(event.getAmount() + ClayWork.crack(victim));
        }
        if (victim instanceof ServerPlayer player && player.hasEffect(ModEffects.CLAY_COAT)
                && event.getSource().getDirectEntity() == attacker && Targets.canHurt(player, attacker)) {
            ClayWork.smear(attacker, 1);
        }
    }
}
