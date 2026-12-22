package com.illia.bellwardens.data;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.combat.Guard;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.energy.BodyReinforcement;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.network.ModNetwork;
import com.illia.bellwardens.registry.ModAttachments;
import com.illia.bellwardens.technique.AttunementRitual;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Життєвий цикл даних: вхід, відродження, зміна виміру, щотикове оновлення й досвід за вбивства. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class WardenDataEvents {
    private static final int SYNC_INTERVAL = 5;

    private WardenDataEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WardenData data = WardenData.get(player);
            if (data.isNew()) {
                data.setEnergy(data.maxEnergy());
            }
            ModNetwork.syncAll(player);
            if (data.attunement() == null && ServerConfig.RANDOM_ATTUNEMENT.get()) {
                AttunementRitual.awakenRandom(player);
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (!event.isEndConquered()) {
                WardenData data = WardenData.get(player);
                data.setExhaustedTicks(0);
                data.clearCooldowns();
                data.setEnergy(data.maxEnergy() / 2);
            }
            ModNetwork.syncAll(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Meditation.stop(player);
            WardenData.get(player).stopCasting();
            SecondBreath.stop(player);
            Guard.end(player);
            ModNetwork.syncAll(player);
        }
    }

    /** Гравець, який щойно побачив іншого, має одразу бачити його ауру. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            ModNetwork.sendAuraTo(viewer, target);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || !player.isAlive()) {
            return;
        }
        AbilityExecutor.tick(player);
        Meditation.tick(player);
        BodyReinforcement.tick(player);
        ResonanceManager.tick(player);
        if (player.tickCount % SYNC_INTERVAL == 0 && player.getData(ModAttachments.WARDEN).consumeDirty()) {
            ModNetwork.syncData(player);
        }
    }

    /** Ворожі істоти дають досвід: половину свого максимального здоров'я. */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (event.getEntity() instanceof Enemy
                && event.getSource().getEntity() instanceof ServerPlayer player
                && !(player instanceof FakePlayer)) {
            ResonanceManager.giveXp(player, Math.round(event.getEntity().getMaxHealth() / 2));
            SecondBreath.onKill(player);
        }
    }
}
