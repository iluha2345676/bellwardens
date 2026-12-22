package com.illia.bellwardens.network;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.SkillNode;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Клієнт → сервер: гравець хоче відкрити вузол дерева. Очки й порядок перевіряє сервер. */
public record UnlockSkillPayload(SkillNode node) implements CustomPacketPayload {
    public static final Type<UnlockSkillPayload> TYPE = new Type<>(Bellwardens.id("unlock_skill"));
    public static final StreamCodec<FriendlyByteBuf, UnlockSkillPayload> STREAM_CODEC =
            NeoForgeStreamCodecs.enumCodec(SkillNode.class).map(UnlockSkillPayload::new, UnlockSkillPayload::node);

    static void handle(UnlockSkillPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && WardenData.get(player).unlock(payload.node)) {
            player.playNotifySound(ModSounds.SKILL_UNLOCK.get(), SoundSource.PLAYERS, 0.8f, 1f);
            ModNetwork.syncData(player);
        }
    }

    @Override
    public Type<UnlockSkillPayload> type() {
        return TYPE;
    }
}
