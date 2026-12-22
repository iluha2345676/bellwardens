package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.combat.Dodge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: ривок. Напрямок відносно погляду, кожне число -1, 0 або 1. */
public record DodgePayload(byte forward, byte left) implements CustomPacketPayload {
    public static final Type<DodgePayload> TYPE = new Type<>(Bellwardens.id("dodge"));
    public static final StreamCodec<ByteBuf, DodgePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, DodgePayload::forward,
            ByteBufCodecs.BYTE, DodgePayload::left,
            DodgePayload::new);

    static void handle(DodgePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Dodge.tryDodge(player, Integer.signum(payload.forward), Integer.signum(payload.left));
        }
    }

    @Override
    public Type<DodgePayload> type() {
        return TYPE;
    }
}
