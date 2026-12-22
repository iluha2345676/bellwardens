package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.projectile.FootstepsEntity;
import com.illia.bellwardens.entity.projectile.GreatHushEntity;
import com.illia.bellwardens.entity.projectile.NookEntity;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Зв'язує тишу з подіями гри: удари, біль, помітність, звуки кроків, вибухи в глухому куті. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class VoicelessEvents {
    private static final float MUFFLED_HIT = 0.75f;

    private VoicelessEvents() {}

    @SubscribeEvent
    public static void onStrike(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.MUFFLED)) {
            event.setAmount(event.getAmount() * MUFFLED_HIT);
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == victim || player instanceof FakePlayer
                || !WardenData.get(player).isVoiceless()) {
            return;
        }
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && event.getAmount() > 0) {
            event.setAmount(event.getAmount() * Silence.strike(player, victim));
        }
        if (GreatHushEntity.swallow(player, victim, event.getAmount())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0 && WardenData.get(player).isVoiceless()) {
            Silence.spill(player);
        }
    }

    /** Що більше в Безголосому тиші, то пізніше його помічають. */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && WardenData.get(player).isVoiceless()) {
            WardenData data = WardenData.get(player);
            event.modifyVisibility(1 - 0.5 * data.energy() / data.maxEnergy());
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity seeker = event.getEntity();
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null || seeker instanceof BrokenWordEntity) {
            return;
        }
        boolean lost = target instanceof ServerPlayer player && HushWalk.hides(player, seeker)
                || seeker.hasEffect(ModEffects.MUFFLED) && seeker.distanceToSqr(target) > 16
                || FootstepsEntity.isLured(seeker);
        if (lost) {
            event.setCanceled(true);
        }
    }

    /** Скалкові сенсори й Вартовий не чують німої ходи. */
    @SubscribeEvent
    public static void onVibration(VanillaGameEvent event) {
        if (event.getCause() instanceof ServerPlayer player && HushWalk.isActive(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start event) {
        if (event.getLevel() instanceof ServerLevel level && NookEntity.absorb(level, event.getExplosion().center())) {
            event.setCanceled(true);
        }
    }
}
