package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.hud.RankUpOverlay;
import com.illia.bellwardens.data.Rank;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → власник: новий ранг, показати анімацію. */
public record RankUpPayload(Rank rank) implements CustomPacketPayload {
    public static final Type<RankUpPayload> TYPE = new Type<>(Bellwardens.id("rank_up"));
    public static final StreamCodec<FriendlyByteBuf, RankUpPayload> STREAM_CODEC =
            NeoForgeStreamCodecs.enumCodec(Rank.class).map(RankUpPayload::new, RankUpPayload::rank);

    static void handle(RankUpPayload payload, IPayloadContext context) {
        RankUpOverlay.play(payload.rank);
    }

    @Override
    public Type<RankUpPayload> type() {
        return TYPE;
    }
}
