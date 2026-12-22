package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.combat.Combo;
import com.illia.bellwardens.combat.Guard;
import com.illia.bellwardens.combat.OnBeatStrike;
import com.illia.bellwardens.energy.BodyReinforcement;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.expanse.SmallCircle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: гравець натиснув клавішу дії. Умови перевіряє сервер. */
public record PlayerActionPayload(Action action) implements CustomPacketPayload {
    public enum Action { REINFORCE, MEDITATE, EXPANSE_BEGIN, EXPANSE_CANCEL, CIRCLE, BEAT, FINISH, GUARD_BEGIN, GUARD_END, BREATHE }

    public static final Type<PlayerActionPayload> TYPE = new Type<>(Bellwardens.id("player_action"));
    public static final StreamCodec<FriendlyByteBuf, PlayerActionPayload> STREAM_CODEC =
            NeoForgeStreamCodecs.enumCodec(Action.class).map(PlayerActionPayload::new, PlayerActionPayload::action);

    static void handle(PlayerActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            switch (payload.action) {
                case REINFORCE -> BodyReinforcement.toggle(player);
                case MEDITATE -> Meditation.toggle(player);
                case EXPANSE_BEGIN -> ExpanseManager.beginGesture(player);
                case EXPANSE_CANCEL -> ExpanseManager.cancelGesture(player);
                case CIRCLE -> SmallCircle.press(player);
                case BEAT -> OnBeatStrike.press(player);
                case FINISH -> Combo.finish(player);
                case GUARD_BEGIN -> Guard.begin(player);
                case GUARD_END -> Guard.end(player);
                case BREATHE -> SecondBreath.toggle(player);
            }
        }
    }

    @Override
    public Type<PlayerActionPayload> type() {
        return TYPE;
    }
}
