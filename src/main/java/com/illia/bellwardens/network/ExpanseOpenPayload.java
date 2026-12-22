package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.expanse.ExpanseCinematic;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → усі поруч: хтось відкриває обшир, показати назву й камеру. */
public record ExpanseOpenPayload(int openerId, Attunement attunement) implements CustomPacketPayload {
    public static final Type<ExpanseOpenPayload> TYPE = new Type<>(Bellwardens.id("expanse_open"));
    public static final StreamCodec<FriendlyByteBuf, ExpanseOpenPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ExpanseOpenPayload::openerId,
            NeoForgeStreamCodecs.enumCodec(Attunement.class), ExpanseOpenPayload::attunement,
            ExpanseOpenPayload::new);

    static void handle(ExpanseOpenPayload payload, IPayloadContext context) {
        ExpanseCinematic.play(payload);
    }

    @Override
    public Type<ExpanseOpenPayload> type() {
        return TYPE;
    }
}
