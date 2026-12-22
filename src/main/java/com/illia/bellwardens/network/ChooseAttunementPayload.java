package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.AttunementRitual;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: вибраний у ритуалі лад. */
public record ChooseAttunementPayload(Attunement attunement) implements CustomPacketPayload {
    public static final Type<ChooseAttunementPayload> TYPE = new Type<>(Bellwardens.id("choose_attunement"));
    public static final StreamCodec<FriendlyByteBuf, ChooseAttunementPayload> STREAM_CODEC = NeoForgeStreamCodecs
            .enumCodec(Attunement.class).map(ChooseAttunementPayload::new, ChooseAttunementPayload::attunement);

    static void handle(ChooseAttunementPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            AttunementRitual.choose(player, payload.attunement);
        }
    }

    @Override
    public Type<ChooseAttunementPayload> type() {
        return TYPE;
    }
}
