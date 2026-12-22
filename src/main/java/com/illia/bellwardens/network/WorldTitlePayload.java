package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.zone.ClientZone;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → усі в селі: великий напис на початку й наприкінці Ночі без дзвонів. */
public record WorldTitlePayload(Kind kind) implements CustomPacketPayload {
    public enum Kind { NIGHT, NIGHT_WON, NIGHT_LOST }

    public static final Type<WorldTitlePayload> TYPE = new Type<>(Bellwardens.id("world_title"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WorldTitlePayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Kind.class), WorldTitlePayload::kind,
            WorldTitlePayload::new);

    static void handle(WorldTitlePayload payload, IPayloadContext context) {
        ClientZone.showTitle(payload.kind);
    }

    @Override
    public Type<WorldTitlePayload> type() {
        return TYPE;
    }
}
