package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.block.OreEcho;
import com.illia.bellwardens.client.render.OreEchoRenderer;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → клієнт: де поруч озвалася на дзвін руда. */
public record OreEchoPayload(BlockPos bell, List<BlockPos> ores) implements CustomPacketPayload {
    public static final Type<OreEchoPayload> TYPE = new Type<>(Bellwardens.id("ore_echo"));
    public static final StreamCodec<ByteBuf, OreEchoPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OreEchoPayload::bell,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(OreEcho.LIMIT)), OreEchoPayload::ores,
            OreEchoPayload::new);

    static void handle(OreEchoPayload payload, IPayloadContext context) {
        OreEchoRenderer.show(payload.bell, payload.ores);
    }

    @Override
    public Type<OreEchoPayload> type() {
        return TYPE;
    }
}
