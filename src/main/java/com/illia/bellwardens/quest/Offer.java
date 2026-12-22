package com.illia.bellwardens.quest;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** Пропозиція на стіні прохань: ще без місця, лише слова й щабель. */
public record Offer(QuestKind kind, int tier, int story, boolean taken) {
    public static final StreamCodec<RegistryFriendlyByteBuf, Offer> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(QuestKind.class), Offer::kind,
            ByteBufCodecs.VAR_INT, Offer::tier,
            ByteBufCodecs.VAR_INT, Offer::story,
            ByteBufCodecs.BOOL, Offer::taken,
            Offer::new);
}
