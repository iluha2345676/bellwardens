package com.illia.bellwardens.ability;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.network.AbilityStatsPayload;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Читає баланс із data/&lt;простір&gt;/ability_stats/*.json і надсилає його клієнтам. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class AbilityStatsLoader extends SimpleJsonResourceReloadListener {
    private static volatile Map<ResourceLocation, AbilityStats> stats = Map.of();

    private AbilityStatsLoader() {
        super(new Gson(), "ability_stats");
    }

    public static AbilityStats get(ResourceLocation ability) {
        return stats.getOrDefault(ability, AbilityStats.EMPTY);
    }

    /** Замінює таблицю даними з сервера. */
    public static void accept(Map<ResourceLocation, AbilityStats> received) {
        stats = Map.copyOf(received);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, AbilityStats> loaded = new HashMap<>();
        files.forEach((id, json) -> AbilityStats.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> Bellwardens.LOGGER.error("Bad ability stats {}: {}", id, error))
                .ifPresent(value -> loaded.put(id, value)));
        accept(loaded);
    }

    @SubscribeEvent
    public static void onAddListeners(AddReloadListenerEvent event) {
        event.addListener(new AbilityStatsLoader());
    }

    @SubscribeEvent
    public static void onSync(OnDatapackSyncEvent event) {
        AbilityStatsPayload payload = new AbilityStatsPayload(stats);
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }
}
