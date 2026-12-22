package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.ritual.RitualScreen;
import com.illia.bellwardens.client.gui.ritual.VoicelessScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → клієнт: дзвін відгукнувся, відкрити вибір ладу або прощання з голосом. */
public record OpenRitualPayload(boolean silence) implements CustomPacketPayload {
    public static final Type<OpenRitualPayload> TYPE = new Type<>(Bellwardens.id("open_ritual"));
    public static final StreamCodec<ByteBuf, OpenRitualPayload> STREAM_CODEC = 
            ByteBufCodecs.BOOL.map(OpenRitualPayload::new, OpenRitualPayload::silence);

    static void handle(OpenRitualPayload payload, IPayloadContext context) {
        if (payload.silence) {
            VoicelessScreen.open();
        } else {
            RitualScreen.open();
        }
    }

    @Override
    public Type<OpenRitualPayload> type() {
        return TYPE;
    }
}
