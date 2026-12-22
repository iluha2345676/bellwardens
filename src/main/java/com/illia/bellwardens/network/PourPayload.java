package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.casting.Casting;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: почати лиття за рецептом. */
public record PourPayload(BlockPos table, ResourceLocation recipe) implements CustomPacketPayload {
    public static final Type<PourPayload> TYPE = new Type<>(Bellwardens.id("pour"));
    public static final StreamCodec<ByteBuf, PourPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PourPayload::table,
            ResourceLocation.STREAM_CODEC, PourPayload::recipe,
            PourPayload::new);

    static void handle(PourPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Casting.begin(player, payload.table, payload.recipe);
        }
    }

    @Override
    public Type<PourPayload> type() {
        return TYPE;
    }
}
