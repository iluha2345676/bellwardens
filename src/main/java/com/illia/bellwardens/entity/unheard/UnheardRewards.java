package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.shard.BellShard;
import com.illia.bellwardens.world.VillageDread;
import com.illia.bellwardens.world.zone.QuietZones;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Що лишається після Нечутого: досвід, запис у кодексі, спокій у селі й зрідка уламок Першого Дзвона. */
final class UnheardRewards {
    private UnheardRewards() {}

    /** Істоту вислухали. Це дає в півтора раза більше досвіду, ніж бій. */
    static void heard(ServerPlayer player, Unheard unheard) {
        UnheardKind kind = unheard.kind();
        WardenData data = WardenData.get(player);
        boolean first = data.bestiary().heard(kind) == 0;
        data.bestiary().addHeard(kind);
        data.markDirty();
        ResonanceManager.giveXp(player, (int) Math.round(kind.health() * 0.75));
        player.sendSystemMessage(Component.translatable(first ? "message.bellwardens.unheard_first" : "message.bellwardens.unheard_heard",
                kind.displayName(), kind.promise()));
        settle(unheard, 8);
        QuietZones.quieted(unheard);
        shard(player, unheard, 0.3f);
    }

    /** Істоту здолали. Досвід за бій нараховує WardenDataEvents, як і за інших ворогів. */
    static void silenced(ServerPlayer player, Unheard unheard) {
        WardenData data = WardenData.get(player);
        data.bestiary().addSilenced(unheard.kind());
        data.markDirty();
        settle(unheard, 3);
        QuietZones.quieted(unheard);
        shard(player, unheard, 0.12f);
    }

    private static void settle(Unheard unheard, int weight) {
        VillageDread.of((ServerLevel) unheard.level()).change(unheard.blockPosition(), -weight * (1 + unheard.kind().rank().ordinal()));
    }

    /** Важкі Нечуті часом носять уламок, якого гравцеві ще бракує. */
    private static void shard(ServerPlayer player, Unheard unheard, float chance) {
        int weight = unheard.kind().rank().ordinal() - UnheardRank.ROAR.ordinal();
        if (weight < 0 || unheard.getRandom().nextFloat() >= chance * (1 + weight)) {
            return;
        }
        List<BellShard> missing = Stream.of(BellShard.values()).filter(shard -> !WardenData.get(player).shards().found().contains(shard)).toList();
        if (!missing.isEmpty()) {
            unheard.spawnAtLocation(ModItems.SHARDS.get(missing.get(unheard.getRandom().nextInt(missing.size()))).get());
        }
    }
}
