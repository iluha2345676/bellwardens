package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.zone.ClientZone;
import com.illia.bellwardens.world.zone.BellNight;
import com.illia.bellwardens.world.zone.QuietZone;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → гравець: стан найближчої тихої зони двічі на секунду. Нульовий радіус означає, що тиші поруч немає. */
public record ZoneStatePayload(BlockPos center, float radius, int bells, int freed, float noise, int dreaming, int lost) implements CustomPacketPayload {
    public static final Type<ZoneStatePayload> TYPE = new Type<>(Bellwardens.id("zone_state"));
    private static final ZoneStatePayload NONE = new ZoneStatePayload(BlockPos.ZERO, 0, 0, 0, 0, -1, 0);
    public static final StreamCodec<RegistryFriendlyByteBuf, ZoneStatePayload> STREAM_CODEC = StreamCodec.of((buffer, state) -> {
        buffer.writeBlockPos(state.center);
        buffer.writeFloat(state.radius);
        buffer.writeByte(state.bells);
        buffer.writeByte(state.freed);
        buffer.writeFloat(state.noise);
        buffer.writeByte(state.dreaming);
        buffer.writeByte(state.lost);
    }, buffer -> new ZoneStatePayload(buffer.readBlockPos(), buffer.readFloat(), buffer.readByte(), buffer.readByte(), buffer.readFloat(), buffer.readByte(), buffer.readByte()));

    /** Хто зараз бачить тишу: решті не треба щоразу повторювати, що її немає. */
    private static final Set<UUID> WATCHING = new HashSet<>();

    /** Надсилає стан зони, а коли гравець її покинув, один раз каже, що тиша позаду. */
    public static void send(ServerPlayer player, QuietZone zone) {
        if (zone == null) {
            if (WATCHING.remove(player.getUUID())) {
                PacketDistributor.sendToPlayer(player, NONE);
            }
            return;
        }
        WATCHING.add(player.getUUID());
        BellNight night = zone.night();
        PacketDistributor.sendToPlayer(player, new ZoneStatePayload(zone.center(), zone.radius(), zone.bells(), zone.freed(), zone.noise(),
                night == null ? -1 : night.dreaming(), night == null ? 0 : night.lost()));
    }

    /** Чи це ніч без дзвонів, а не звичайна тиха зона. */
    public boolean isNight() {
        return dreaming >= 0;
    }

    static void handle(ZoneStatePayload payload, IPayloadContext context) {
        ClientZone.accept(payload.radius <= 0 ? null : payload);
    }

    @Override
    public Type<ZoneStatePayload> type() {
        return TYPE;
    }
}
