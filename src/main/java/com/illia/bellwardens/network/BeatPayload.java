package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.combat.ClientCombat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → гравець: дзвін у цілі розгойдано, влучено в такт або пропущено. */
public record BeatPayload(Kind kind, int contact, int window, int peal) implements CustomPacketPayload {
    /** SWING: язик почав рух. HIT: влучання. FULL: передзвін завершено. MISS: повз такт. */
    public enum Kind { SWING, HIT, FULL, MISS }

    public static final Type<BeatPayload> TYPE = new Type<>(Bellwardens.id("beat"));
    public static final StreamCodec<FriendlyByteBuf, BeatPayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Kind.class), BeatPayload::kind,
            ByteBufCodecs.VAR_INT, BeatPayload::contact,
            ByteBufCodecs.VAR_INT, BeatPayload::window,
            ByteBufCodecs.VAR_INT, BeatPayload::peal,
            BeatPayload::new);

    static void handle(BeatPayload payload, IPayloadContext context) {
        ClientCombat.onBeat(payload);
    }

    @Override
    public Type<BeatPayload> type() {
        return TYPE;
    }
}
