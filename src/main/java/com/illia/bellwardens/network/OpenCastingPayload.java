package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.casting.CastingScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → клієнт: відкрити екран ливарного столу. */
public record OpenCastingPayload(BlockPos table) implements CustomPacketPayload {
    public static final Type<OpenCastingPayload> TYPE = new Type<>(Bellwardens.id("open_casting"));
    public static final StreamCodec<ByteBuf, OpenCastingPayload> STREAM_CODEC =
            BlockPos.STREAM_CODEC.map(OpenCastingPayload::new, OpenCastingPayload::table);

    static void handle(OpenCastingPayload payload, IPayloadContext context) {
        CastingScreen.open(payload.table);
    }

    @Override
    public Type<OpenCastingPayload> type() {
        return TYPE;
    }
}
