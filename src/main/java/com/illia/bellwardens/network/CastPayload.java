package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.client.anim.HandGestures;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → усі поруч: гравець почав здібність, показати жест. */
public record CastPayload(int entityId, Gesture gesture, int castTime) implements CustomPacketPayload {
    /** Значення castTime, яке перериває жест. */
    public static final int CANCEL = -1;

    public static final Type<CastPayload> TYPE = new Type<>(Bellwardens.id("cast"));
    public static final StreamCodec<FriendlyByteBuf, CastPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CastPayload::entityId,
            NeoForgeStreamCodecs.enumCodec(Gesture.class), CastPayload::gesture,
            ByteBufCodecs.VAR_INT, CastPayload::castTime,
            CastPayload::new);

    static void handle(CastPayload payload, IPayloadContext context) {
        HandGestures.start(payload);
    }

    @Override
    public Type<CastPayload> type() {
        return TYPE;
    }
}
