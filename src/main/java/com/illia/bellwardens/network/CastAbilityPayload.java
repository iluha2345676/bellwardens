package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.AbilityExecutor;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: гравець вибрав здібність за місцем на колесі. */
public record CastAbilityPayload(int slot) implements CustomPacketPayload {
    public static final Type<CastAbilityPayload> TYPE = new Type<>(Bellwardens.id("cast_ability"));
    public static final StreamCodec<ByteBuf, CastAbilityPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(CastAbilityPayload::new, CastAbilityPayload::slot);

    static void handle(CastAbilityPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            AbilityExecutor.tryCast(player, payload.slot);
        }
    }

    @Override
    public Type<CastAbilityPayload> type() {
        return TYPE;
    }
}
