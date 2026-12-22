package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: дати обітницю або повернути слово. Умови перевіряє сервер. */
public record VowPayload(Vow vow, boolean swear) implements CustomPacketPayload {
    public static final Type<VowPayload> TYPE = new Type<>(Bellwardens.id("vow"));
    public static final StreamCodec<FriendlyByteBuf, VowPayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Vow.class), VowPayload::vow,
            ByteBufCodecs.BOOL, VowPayload::swear,
            VowPayload::new);

    static void handle(VowPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            if (payload.swear) {
                VowManager.swear(player, payload.vow);
            } else {
                VowManager.release(player, payload.vow);
            }
        }
    }

    @Override
    public Type<VowPayload> type() {
        return TYPE;
    }
}
