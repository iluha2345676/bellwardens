package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.expanse.ClientArena;
import com.illia.bellwardens.entity.boss.PromiseKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → учасники: обшир боса, час у ньому, число для малювання й скільки ще правила стоятимуть. */
public record ArenaStatePayload(boolean active, PromiseKind kind, BlockPos center, int age, int data, int pause) implements CustomPacketPayload {
    public static final ArenaStatePayload NONE = new ArenaStatePayload(false, PromiseKind.FIELD_WATCH, BlockPos.ZERO, 0, 0, 0);
    public static final Type<ArenaStatePayload> TYPE = new Type<>(Bellwardens.id("arena_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArenaStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ArenaStatePayload::active,
            NeoForgeStreamCodecs.enumCodec(PromiseKind.class), ArenaStatePayload::kind,
            BlockPos.STREAM_CODEC, ArenaStatePayload::center,
            ByteBufCodecs.VAR_INT, ArenaStatePayload::age,
            ByteBufCodecs.VAR_INT, ArenaStatePayload::data,
            ByteBufCodecs.VAR_INT, ArenaStatePayload::pause,
            ArenaStatePayload::new);

    static void handle(ArenaStatePayload payload, IPayloadContext context) {
        ClientArena.accept(payload);
    }

    @Override
    public Type<ArenaStatePayload> type() {
        return TYPE;
    }
}
