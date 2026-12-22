package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.combat.DamageNumbers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → нападник: скільки шкоди завдано. */
public record DamageNumberPayload(int entityId, float amount, Kind kind) implements CustomPacketPayload {
    /** Вид шкоди задає колір і розмір числа. */
    public enum Kind { PLAIN, ABILITY, BEAT }

    public static final Type<DamageNumberPayload> TYPE = new Type<>(Bellwardens.id("damage_number"));
    public static final StreamCodec<FriendlyByteBuf, DamageNumberPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DamageNumberPayload::entityId,
            ByteBufCodecs.FLOAT, DamageNumberPayload::amount,
            NeoForgeStreamCodecs.enumCodec(Kind.class), DamageNumberPayload::kind,
            DamageNumberPayload::new);

    static void handle(DamageNumberPayload payload, IPayloadContext context) {
        DamageNumbers.add(payload);
    }

    @Override
    public Type<DamageNumberPayload> type() {
        return TYPE;
    }
}
