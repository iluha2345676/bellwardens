package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.expanse.ClientExpanse;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сервер → учасники: стан обширу для HUD, неба й води. Balance від'ємний, коли зіткнення немає. */
public record ExpanseStatePayload(boolean active, Attunement attunement, BlockPos center, Component owner, boolean own,
                                  int age, int timeLeft, int fullTime, float strength, float balance, Component rival,
                                  boolean rivalSelf, Attunement rivalAttunement) implements CustomPacketPayload {
    public static final ExpanseStatePayload NONE = new ExpanseStatePayload(false, Attunement.TIDE, BlockPos.ZERO,
            Component.empty(), false, 0, 0, 1, 0, -1, Component.empty(), false, Attunement.TIDE);

    public static final Type<ExpanseStatePayload> TYPE = new Type<>(Bellwardens.id("expanse_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ExpanseStatePayload> STREAM_CODEC =
            StreamCodec.ofMember(ExpanseStatePayload::write, ExpanseStatePayload::read);

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBoolean(active);
        buffer.writeEnum(attunement);
        buffer.writeBlockPos(center);
        ComponentSerialization.STREAM_CODEC.encode(buffer, owner);
        buffer.writeBoolean(own);
        buffer.writeVarInt(age);
        buffer.writeVarInt(timeLeft);
        buffer.writeVarInt(fullTime);
        buffer.writeFloat(strength);
        buffer.writeFloat(balance);
        ComponentSerialization.STREAM_CODEC.encode(buffer, rival);
        buffer.writeBoolean(rivalSelf);
        buffer.writeEnum(rivalAttunement);
    }

    private static ExpanseStatePayload read(RegistryFriendlyByteBuf buffer) {
        return new ExpanseStatePayload(buffer.readBoolean(), buffer.readEnum(Attunement.class), buffer.readBlockPos(),
                ComponentSerialization.STREAM_CODEC.decode(buffer), buffer.readBoolean(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readFloat(), buffer.readFloat(),
                ComponentSerialization.STREAM_CODEC.decode(buffer), buffer.readBoolean(), buffer.readEnum(Attunement.class));
    }

    static void handle(ExpanseStatePayload payload, IPayloadContext context) {
        ClientExpanse.accept(payload);
    }

    @Override
    public Type<ExpanseStatePayload> type() {
        return TYPE;
    }
}
