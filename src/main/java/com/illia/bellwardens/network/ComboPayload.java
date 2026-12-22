package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.combat.ClientCombat;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → гравець: скільки ударів у ланцюжку. Finished означає, що щойно відбулося завершення. */
public record ComboPayload(int hits, boolean finished) implements CustomPacketPayload {
    public static final Type<ComboPayload> TYPE = new Type<>(Bellwardens.id("combo"));
    public static final StreamCodec<ByteBuf, ComboPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ComboPayload::hits,
            ByteBufCodecs.BOOL, ComboPayload::finished,
            ComboPayload::new);

    static void handle(ComboPayload payload, IPayloadContext context) {
        ClientCombat.onCombo(payload);
    }

    @Override
    public Type<ComboPayload> type() {
        return TYPE;
    }
}
