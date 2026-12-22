package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.shard.BellShard;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Що дає дотримана наостанок велика обіцянка: запис у кодексі, запас відгону й уламок Першого Дзвона. */
final class BossRewards {
    private BossRewards() {}

    static void give(ServerPlayer player, GreatPromise boss) {
        PromiseKind kind = boss.kind();
        WardenData data = WardenData.get(player);
        boolean first = data.bestiary().fulfilled(kind) == 0;
        data.bestiary().addFulfilled(kind);
        data.markDirty();
        ResonanceManager.giveXp(player, first ? 400 : 200);
        player.sendSystemMessage(Component.translatable(first ? "message.bellwardens.boss_first" : "message.bellwardens.boss_again",
                kind.displayName(), kind.promise()));
        List<BellShard> missing = Stream.of(BellShard.values()).filter(shard -> !data.shards().found().contains(shard)).toList();
        if (first && !missing.isEmpty()) {
            ItemStack shard = new ItemStack(ModItems.SHARDS.get(missing.get(boss.getRandom().nextInt(missing.size()))).get());
            if (!player.getInventory().add(shard)) {
                player.drop(shard, false);
            }
            player.sendSystemMessage(Component.translatable("message.bellwardens.boss_shard"));
        }
    }
}
