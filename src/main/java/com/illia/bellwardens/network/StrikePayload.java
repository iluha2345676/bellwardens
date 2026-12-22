package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.anim.StrikeAnimations;
import com.illia.bellwardens.combat.Strike;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → усі поруч: гравець зробив бойовий рух. */
public record StrikePayload(int entityId, Strike strike) implements CustomPacketPayload {
    public static final Type<StrikePayload> TYPE = new Type<>(Bellwardens.id("strike"));
    public static final StreamCodec<FriendlyByteBuf, StrikePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StrikePayload::entityId,
            NeoForgeStreamCodecs.enumCodec(Strike.class), StrikePayload::strike,
            StrikePayload::new);

    public static void send(ServerPlayer player, Strike strike) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new StrikePayload(player.getId(), strike));
    }

    static void handle(StrikePayload payload, IPayloadContext context) {
        StrikeAnimations.start(payload);
    }

    @Override
    public Type<StrikePayload> type() {
        return TYPE;
    }
}
