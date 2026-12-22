package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.shard.BellShard;
import com.illia.bellwardens.shard.ShardManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: надіти уламок на пояс або зняти його. */
public record ShardPayload(BellShard shard, boolean wear) implements CustomPacketPayload {
    public static final Type<ShardPayload> TYPE = new Type<>(Bellwardens.id("shard"));
    public static final StreamCodec<FriendlyByteBuf, ShardPayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(BellShard.class), ShardPayload::shard,
            ByteBufCodecs.BOOL, ShardPayload::wear,
            ShardPayload::new);

    static void handle(ShardPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ShardManager.change(player, payload.shard, payload.wear);
        }
    }

    @Override
    public Type<ShardPayload> type() {
        return TYPE;
    }
}
