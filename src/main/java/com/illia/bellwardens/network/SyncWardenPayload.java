package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → власник: повний стан дзвонаря. */
public record SyncWardenPayload(WardenData data) implements CustomPacketPayload {
    public static final Type<SyncWardenPayload> TYPE = new Type<>(Bellwardens.id("sync_warden"));
    public static final StreamCodec<ByteBuf, SyncWardenPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodec(WardenData.CODEC).map(SyncWardenPayload::new, SyncWardenPayload::data);

    static void handle(SyncWardenPayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.WARDEN, payload.data);
    }

    @Override
    public Type<SyncWardenPayload> type() {
        return TYPE;
    }
}
