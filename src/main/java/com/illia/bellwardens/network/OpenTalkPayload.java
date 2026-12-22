package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.talk.TalkScreen;
import com.illia.bellwardens.entity.folk.FolkKind;
import com.illia.bellwardens.quest.Offer;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → гравець: відкрити розмову з людиною або стіну прохань, якщо людини немає. */
public record OpenTalkPayload(Optional<FolkKind> kind, BlockPos source, List<Offer> offers) implements CustomPacketPayload {
    public static final Type<OpenTalkPayload> TYPE = new Type<>(Bellwardens.id("open_talk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenTalkPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(NeoForgeStreamCodecs.enumCodec(FolkKind.class)), OpenTalkPayload::kind,
            BlockPos.STREAM_CODEC, OpenTalkPayload::source,
            Offer.STREAM_CODEC.apply(ByteBufCodecs.list()), OpenTalkPayload::offers,
            OpenTalkPayload::new);

    static void handle(OpenTalkPayload payload, IPayloadContext context) {
        TalkScreen.open(payload.kind.orElse(null), payload.source, payload.offers);
    }

    @Override
    public Type<OpenTalkPayload> type() {
        return TYPE;
    }
}
