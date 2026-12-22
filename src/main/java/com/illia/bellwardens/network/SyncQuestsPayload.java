package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.registry.ModAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → власник: взяте прохання й лічба виконаних. */
public record SyncQuestsPayload(QuestLog log) implements CustomPacketPayload {
    public static final Type<SyncQuestsPayload> TYPE = new Type<>(Bellwardens.id("sync_quests"));
    public static final StreamCodec<ByteBuf, SyncQuestsPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodec(QuestLog.CODEC).map(SyncQuestsPayload::new, SyncQuestsPayload::log);

    static void handle(SyncQuestsPayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.QUESTS, payload.log);
    }

    @Override
    public Type<SyncQuestsPayload> type() {
        return TYPE;
    }
}
