package com.illia.bellwardens.expanse;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.combat.Guard;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.BodyReinforcement;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.entity.expanse.ExpanseShellEntity;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.network.CastPayload;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.DimensionTransition;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Веде всі обшири сервера: жест відкриття, зіткнення, щотикове оновлення й повернення тих, хто застряг. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class ExpanseManager {
    private static final int RECOVERY_TICKS = 200;

    private static final List<Expanse> ACTIVE = new ArrayList<>();
    /** Скільки тіків гравець уже тримає жест. */
    private static final Map<UUID, Integer> CHARGING = new HashMap<>();
    /** Ділянки, що лишилися зайнятими після збою, і час, відведений на повернення істот. */
    private static final Map<Integer, Integer> RECOVERING = new HashMap<>();

    private ExpanseManager() {}

    public static boolean isCharging(ServerPlayer player) {
        return CHARGING.containsKey(player.getUUID());
    }

    /** Обшир, усередині якого перебуває істота, або null. */
    public static Expanse at(Entity entity) {
        if (!ExpanseDimension.is(entity.level())) {
            return null;
        }
        for (Expanse expanse : ACTIVE) {
            if (!expanse.isClosed() && expanse.contains(entity)) {
                return expanse;
            }
        }
        return null;
    }

    public static Expanse of(ExpanseShellEntity shell) {
        for (Expanse expanse : ACTIVE) {
            if (!expanse.isClosed() && expanse.shell() == shell) {
                return expanse;
            }
        }
        return null;
    }

    // --- Жест ---

    /** Гравець почав утримувати клавішу. */
    public static boolean beginGesture(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (!player.isAlive() || player.isSpectator() || data.casting() != null || isCharging(player)) {
            return false;
        }
        Component refusal = refusal(player, data);
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        SecondBreath.stop(player);
        Guard.end(player);
        Meditation.stop(player);
        CHARGING.put(player.getUUID(), 0);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new CastPayload(player.getId(), Gesture.LISTEN,
                ExpanseTypes.of(data.attunement()).stats().castTime()));
        player.level().playSound(null, player.blockPosition(), ModSounds.EXPANSE_CHARGE.get(), SoundSource.PLAYERS, 1, 1);
        return true;
    }

    /** Гравець відпустив клавішу зарано або отримав заборону. */
    public static void cancelGesture(ServerPlayer player) {
        if (CHARGING.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                    new CastPayload(player.getId(), Gesture.LISTEN, CastPayload.CANCEL));
        }
    }

    /** Причина відмови або null, якщо обшир можна відкрити. */
    private static Component refusal(ServerPlayer player, WardenData data) {
        if (data.attunement() == null) {
            return Component.translatable("message.bellwardens.no_attunement");
        }
        if (data.isVoiceless()) {
            return Component.translatable("message.bellwardens.no_expanse_voiceless");
        }
        ExpanseType type = ExpanseTypes.of(data.attunement());
        if (type == null) {
            return Component.translatable("message.bellwardens.no_expanse");
        }
        if (data.level() < ServerConfig.EXPANSE_LEVEL.get()) {
            return Component.translatable("message.bellwardens.expanse_level", ServerConfig.EXPANSE_LEVEL.get());
        }
        if (data.burnout() > 0) {
            return Component.translatable("message.bellwardens.burnout", (data.burnout() + 19) / 20);
        }
        BossArena arena = BossArenas.at(player);
        if (arena != null && !arena.canAnswer()) {
            return Component.translatable("message.bellwardens.expanse_busy");
        }
        Expanse around = at(player);
        if (around != null && (around.isOwner(player) || around.clash() != null)) {
            return Component.translatable("message.bellwardens.expanse_busy");
        }
        for (Expanse expanse : ACTIVE) {
            if (expanse.isUnfolding() && expanse.isOwner(player)) {
                return Component.translatable("message.bellwardens.expanse_busy");
            }
        }
        if (data.isExhausted() || data.energy() < type.stats().cost() * (1 - data.control())) {
            return Component.translatable("message.bellwardens.no_energy");
        }
        return null;
    }

    /** Жест завершено: новий обшир або відповідь на чужий. */
    private static void finishGesture(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        Component refusal = refusal(player, data);
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return;
        }
        open(player);
    }

    /** Відкриває обшир без жесту й перевірок рівня. Відгін списується, якщо його вистачає. */
    public static Expanse open(ServerPlayer player) {
        ExpanseType type = ExpanseTypes.of(WardenData.get(player).attunement());
        ServerLevel level = ExpanseDimension.level(player.server);
        if (type == null || level == null || !ResonanceManager.spend(player, type.stats().cost())) {
            return null;
        }
        BossArena arena = BossArenas.at(player);
        if (arena != null) {
            arena.answer(player, type.stats().cooldown());
            return null;
        }
        Expanse rivalExpanse = at(player);
        for (Expanse expanse : ACTIVE) {
            if (rivalExpanse == null && !expanse.isClosed() && !expanse.isOwner(player) && expanse.clash() == null
                    && expanse.isReachableFrom(player)) {
                rivalExpanse = expanse;
            }
        }
        if (rivalExpanse != null) {
            rivalExpanse.challenge(player);
            return rivalExpanse;
        }
        Expanse expanse = new Expanse(player, type, level);
        ACTIVE.add(expanse);
        return expanse;
    }

    /** Після обширу лад мовчить. Обірвана мотузка Мовчальника скорочує цю тишу. */
    static void burnOut(ServerPlayer player, int ticks) {
        BodyReinforcement.stop(player);
        WardenData.get(player).setBurnout(Trinkets.has(player, ModItems.TORN_ROPE) ? ticks * 7 / 10 : ticks);
    }

    // --- Події ---

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        tickGestures(server);
        for (Expanse expanse : List.copyOf(ACTIVE)) {
            if (!expanse.isClosed()) {
                expanse.tick();
            }
        }
        ACTIVE.removeIf(Expanse::isClosed);
        BossArenas.tick();
        ServerLevel level = ExpanseDimension.level(server);
        if (level != null) {
            recover(level);
            for (ServerPlayer player : List.copyOf(level.players())) {
                if (player.isAlive() && at(player) == null && BossArenas.at(player) == null && (Expanse.hasReturnPoint(player)
                        || !player.isCreative() && !player.isSpectator())) {
                    sendStrayHome(player);
                }
            }
        }
    }

    private static void tickGestures(MinecraftServer server) {
        for (UUID id : List.copyOf(CHARGING.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                CHARGING.remove(id);
                continue;
            }
            WardenData data = WardenData.get(player);
            if (!player.isAlive() || player.isSpectator() || refusal(player, data) != null) {
                cancelGesture(player);
            } else if (CHARGING.merge(id, 1, Integer::sum) >= ExpanseTypes.of(data.attunement()).stats().castTime()) {
                CHARGING.remove(id);
                finishGesture(player);
            }
        }
    }

    /** Гравець опинився у вимірі без обширу: наприклад, вийшов із гри посеред бою. */
    private static void sendStrayHome(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        ExpanseTravel.sendHome(player, overworld,
                new DimensionTransition(overworld, player, DimensionTransition.DO_NOTHING).pos());
    }

    private static void recover(ServerLevel level) {
        RECOVERING.replaceAll((plot, ticks) -> ticks - 1);
        for (int plot : List.copyOf(RECOVERING.keySet())) {
            var center = ExpanseDimension.center(plot);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, ExpanseDimension.bounds(center), Expanse::hasReturnPoint)) {
                ExpanseTravel.sendHome(entity, level.getServer().overworld(), level.getServer().overworld().getSharedSpawnPos().getCenter());
            }
            if (RECOVERING.get(plot) <= 0) {
                RECOVERING.remove(plot);
                ExpanseDimension.release(level, new ChunkPos(center), 4);
                ExpanseLedger.get(level).free(plot);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ACTIVE.clear();
        BossArenas.clear();
        CHARGING.clear();
        RECOVERING.clear();
        ServerLevel level = ExpanseDimension.level(event.getServer());
        if (level != null) {
            for (int plot : ExpanseLedger.get(level).plots()) {
                RECOVERING.put(plot, RECOVERY_TICKS);
                ExpanseDimension.hold(level, new ChunkPos(ExpanseDimension.center(plot)), 4);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE.forEach(Expanse::close);
        BossArenas.closeAll();
        ACTIVE.clear();
        CHARGING.clear();
    }

    /** Господар виходить із гри: обшир закривається до запису даних, тому вигорання збережеться. Гостя поверне наступний вхід. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CHARGING.remove(event.getEntity().getUUID());
        for (Expanse expanse : ACTIVE) {
            if (expanse.isOwner(event.getEntity())) {
                expanse.close();
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && event.getNewDamage() > 0) {
            Expanse expanse = at(event.getEntity());
            if (expanse != null) {
                expanse.onHit(attacker, event.getEntity(), event.getNewDamage());
            }
        }
    }
}
