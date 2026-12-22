package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.expanse.ClientArena;
import com.illia.bellwardens.entity.boss.PromiseKind;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → усі поруч: бос відкриває свій обшир, час показати його назву. */
public record ArenaTitlePayload(PromiseKind kind) implements CustomPacketPayload {
    public static final Type<ArenaTitlePayload> TYPE = new Type<>(Bellwardens.id("arena_title"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArenaTitlePayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(PromiseKind.class), ArenaTitlePayload::kind,
            ArenaTitlePayload::new);

    static void handle(ArenaTitlePayload payload, IPayloadContext context) {
        ClientArena.showTitle(payload.kind());
    }

    @Override
    public Type<ArenaTitlePayload> type() {
        return TYPE;
    }
}
