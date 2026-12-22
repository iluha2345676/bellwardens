package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.combat.ClientCombat;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → гравець: почався подих номер index із total. Нулі означають кінець. */
public record BreathPayload(int index, int total) implements CustomPacketPayload {
    public static final Type<BreathPayload> TYPE = new Type<>(Bellwardens.id("breath"));
    public static final StreamCodec<ByteBuf, BreathPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BreathPayload::index,
            ByteBufCodecs.VAR_INT, BreathPayload::total,
            BreathPayload::new);

    static void handle(BreathPayload payload, IPayloadContext context) {
        ClientCombat.onBreath(payload);
    }

    @Override
    public Type<BreathPayload> type() {
        return TYPE;
    }
}
