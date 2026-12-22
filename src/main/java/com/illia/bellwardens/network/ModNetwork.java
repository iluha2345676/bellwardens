package com.illia.bellwardens.network;

import com.illia.bellwardens.data.WardenData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Реєструє пакети моду й містить короткі методи для їх надсилання. */
public final class ModNetwork {
    private static final String VERSION = "12";

    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(PlayerActionPayload.TYPE, PlayerActionPayload.STREAM_CODEC, PlayerActionPayload::handle);
        registrar.playToServer(UnlockSkillPayload.TYPE, UnlockSkillPayload.STREAM_CODEC, UnlockSkillPayload::handle);
        registrar.playToServer(CastAbilityPayload.TYPE, CastAbilityPayload.STREAM_CODEC, CastAbilityPayload::handle);
        registrar.playToServer(ChooseAttunementPayload.TYPE, ChooseAttunementPayload.STREAM_CODEC, ChooseAttunementPayload::handle);
        registrar.playToServer(DodgePayload.TYPE, DodgePayload.STREAM_CODEC, DodgePayload::handle);
        registrar.playToServer(VowPayload.TYPE, VowPayload.STREAM_CODEC, VowPayload::handle);
        registrar.playToServer(PourPayload.TYPE, PourPayload.STREAM_CODEC, PourPayload::handle);
        registrar.playToServer(StopPourPayload.TYPE, StopPourPayload.STREAM_CODEC, StopPourPayload::handle);
        registrar.playToServer(ShardPayload.TYPE, ShardPayload.STREAM_CODEC, ShardPayload::handle);
        registrar.playToServer(TalkActionPayload.TYPE, TalkActionPayload.STREAM_CODEC, TalkActionPayload::handle);
        registrar.playToClient(OpenTalkPayload.TYPE, OpenTalkPayload.STREAM_CODEC, OpenTalkPayload::handle);
        registrar.playToClient(SyncQuestsPayload.TYPE, SyncQuestsPayload.STREAM_CODEC, SyncQuestsPayload::handle);
        registrar.playToClient(ZoneStatePayload.TYPE, ZoneStatePayload.STREAM_CODEC, ZoneStatePayload::handle);
        registrar.playToClient(WorldTitlePayload.TYPE, WorldTitlePayload.STREAM_CODEC, WorldTitlePayload::handle);
        registrar.playToClient(OpenCastingPayload.TYPE, OpenCastingPayload.STREAM_CODEC, OpenCastingPayload::handle);
        registrar.playToClient(OreEchoPayload.TYPE, OreEchoPayload.STREAM_CODEC, OreEchoPayload::handle);
        registrar.playToClient(SyncWardenPayload.TYPE, SyncWardenPayload.STREAM_CODEC, SyncWardenPayload::handle);
        registrar.playToClient(AuraPayload.TYPE, AuraPayload.STREAM_CODEC, AuraPayload::handle);
        registrar.playToClient(RankUpPayload.TYPE, RankUpPayload.STREAM_CODEC, RankUpPayload::handle);
        registrar.playToClient(AbilityStatsPayload.TYPE, AbilityStatsPayload.STREAM_CODEC, AbilityStatsPayload::handle);
        registrar.playToClient(CastPayload.TYPE, CastPayload.STREAM_CODEC, CastPayload::handle);
        registrar.playToClient(OpenRitualPayload.TYPE, OpenRitualPayload.STREAM_CODEC, OpenRitualPayload::handle);
        registrar.playToClient(ExpanseOpenPayload.TYPE, ExpanseOpenPayload.STREAM_CODEC, ExpanseOpenPayload::handle);
        registrar.playToClient(ExpanseStatePayload.TYPE, ExpanseStatePayload.STREAM_CODEC, ExpanseStatePayload::handle);
        registrar.playToClient(ArenaStatePayload.TYPE, ArenaStatePayload.STREAM_CODEC, ArenaStatePayload::handle);
        registrar.playToClient(ArenaTitlePayload.TYPE, ArenaTitlePayload.STREAM_CODEC, ArenaTitlePayload::handle);
        registrar.playToClient(StrikePayload.TYPE, StrikePayload.STREAM_CODEC, StrikePayload::handle);
        registrar.playToClient(ComboPayload.TYPE, ComboPayload.STREAM_CODEC, ComboPayload::handle);
        registrar.playToClient(BeatPayload.TYPE, BeatPayload.STREAM_CODEC, BeatPayload::handle);
        registrar.playToClient(HitStopPayload.TYPE, HitStopPayload.STREAM_CODEC, HitStopPayload::handle);
        registrar.playToClient(DamageNumberPayload.TYPE, DamageNumberPayload.STREAM_CODEC, DamageNumberPayload::handle);
        registrar.playToClient(BreathPayload.TYPE, BreathPayload.STREAM_CODEC, BreathPayload::handle);
    }

    /** Повний стан і аура: після входу, відродження чи зміни виміру. */
    public static void syncAll(ServerPlayer player) {
        syncData(player);
        broadcastAura(player);
    }

    public static void syncData(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncWardenPayload(WardenData.get(player)));
    }

    public static void broadcastAura(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, AuraPayload.of(player));
    }

    public static void sendAuraTo(ServerPlayer viewer, ServerPlayer target) {
        PacketDistributor.sendToPlayer(viewer, AuraPayload.of(target));
    }
}
