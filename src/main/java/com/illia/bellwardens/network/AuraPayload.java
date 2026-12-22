package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.ClientAuras;
import com.illia.bellwardens.combat.CombatState;
import com.illia.bellwardens.data.WardenData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → усі, хто бачить гравця: чи ввімкнені підсилення, медитація й блок і чи він Безголосий. */
public record AuraPayload(int entityId, boolean reinforcing, boolean meditating, boolean guarding, boolean voiceless) implements CustomPacketPayload {
    public static final Type<AuraPayload> TYPE = new Type<>(Bellwardens.id("aura"));
    public static final StreamCodec<ByteBuf, AuraPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AuraPayload::entityId,
            ByteBufCodecs.BOOL, AuraPayload::reinforcing,
            ByteBufCodecs.BOOL, AuraPayload::meditating,
            ByteBufCodecs.BOOL, AuraPayload::guarding,
            ByteBufCodecs.BOOL, AuraPayload::voiceless,
            AuraPayload::new);

    static AuraPayload of(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        return new AuraPayload(player.getId(), data.isReinforcing(), data.isMeditating(), CombatState.get(player).isGuarding(),
                data.isVoiceless());
    }

    static void handle(AuraPayload payload, IPayloadContext context) {
        ClientAuras.update(payload);
    }

    @Override
    public Type<AuraPayload> type() {
        return TYPE;
    }
}
