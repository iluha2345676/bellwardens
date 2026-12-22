package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.folk.FolkKind;
import com.illia.bellwardens.entity.folk.Talk;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: взяти прохання, віддати його, обмінятися, відпочити або спитати дорогу. */
public record TalkActionPayload(Optional<FolkKind> kind, BlockPos source, Talk.Action action, int index) implements CustomPacketPayload {
    public static final Type<TalkActionPayload> TYPE = new Type<>(Bellwardens.id("talk_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TalkActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(NeoForgeStreamCodecs.enumCodec(FolkKind.class)), TalkActionPayload::kind,
            BlockPos.STREAM_CODEC, TalkActionPayload::source,
            NeoForgeStreamCodecs.enumCodec(Talk.Action.class), TalkActionPayload::action,
            ByteBufCodecs.VAR_INT, TalkActionPayload::index,
            TalkActionPayload::new);

    static void handle(TalkActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Talk.act(player, payload.kind.orElse(null), payload.source, payload.action, payload.index);
        }
    }

    @Override
    public Type<TalkActionPayload> type() {
        return TYPE;
    }
}
