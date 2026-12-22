package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.AbilityStats;
import com.illia.bellwardens.ability.AbilityStatsLoader;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → клієнт: таблиця балансу, щоб підказки показували справжні числа. */
public record AbilityStatsPayload(Map<ResourceLocation, AbilityStats> stats) implements CustomPacketPayload {
    public static final Type<AbilityStatsPayload> TYPE = new Type<>(Bellwardens.id("ability_stats"));
    public static final StreamCodec<ByteBuf, AbilityStatsPayload> STREAM_CODEC = ByteBufCodecs
            .<ByteBuf, ResourceLocation, AbilityStats, Map<ResourceLocation, AbilityStats>>map(
                    HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.fromCodec(AbilityStats.CODEC))
            .map(AbilityStatsPayload::new, AbilityStatsPayload::stats);

    static void handle(AbilityStatsPayload payload, IPayloadContext context) {
        AbilityStatsLoader.accept(payload.stats);
    }

    @Override
    public Type<AbilityStatsPayload> type() {
        return TYPE;
    }
}
