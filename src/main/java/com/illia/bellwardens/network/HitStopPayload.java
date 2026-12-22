package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.combat.HitStop;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → усі поруч: вражена істота завмирає на кілька тіків. */
public record HitStopPayload(int entityId, int ticks) implements CustomPacketPayload {
    public static final Type<HitStopPayload> TYPE = new Type<>(Bellwardens.id("hit_stop"));
    public static final StreamCodec<ByteBuf, HitStopPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HitStopPayload::entityId,
            ByteBufCodecs.VAR_INT, HitStopPayload::ticks,
            HitStopPayload::new);

    static void handle(HitStopPayload payload, IPayloadContext context) {
        Entity entity = context.player().level().getEntity(payload.entityId);
        if (entity != null) {
            HitStop.freeze(entity, payload.ticks);
        }
    }

    @Override
    public Type<HitStopPayload> type() {
        return TYPE;
    }
}
