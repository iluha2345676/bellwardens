package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.casting.Casting;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: спинити метал. Level показує, скільки форми заповнено на екрані гравця. */
public record StopPourPayload(float level) implements CustomPacketPayload {
    public static final Type<StopPourPayload> TYPE = new Type<>(Bellwardens.id("stop_pour"));
    public static final StreamCodec<ByteBuf, StopPourPayload> STREAM_CODEC =
            ByteBufCodecs.FLOAT.map(StopPourPayload::new, StopPourPayload::level);

    static void handle(StopPourPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && Float.isFinite(payload.level)) {
            Casting.stop(player, payload.level);
        }
    }

    @Override
    public Type<StopPourPayload> type() {
        return TYPE;
    }
}
