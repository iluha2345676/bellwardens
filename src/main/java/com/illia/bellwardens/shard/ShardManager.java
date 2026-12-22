package com.illia.bellwardens.shard;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.vow.VowManager;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Серверні правила уламків: знайти, надіти, зняти, порахувати місця на поясі. */
public final class ShardManager {
    private static final int SLOTS = 2;
    private static final int DUPLICATE_XP = 60;
    private static final int FOUND_XP = 120;

    private ShardManager() {}

    /** Скільки уламків можна носити: два, ще один дає пояс із гніздами й ще один увесь зібраний Дзвін. */
    public static int slots(Player player) {
        return SLOTS + (Trinkets.has(player, ModItems.SHARD_BELT) ? 1 : 0) + (WardenData.get(player).shards().isWhole() ? 1 : 0);
    }

    /** Уламок стає на своє місце в кодексі. Повторний дає лише досвід. */
    public static void find(ServerPlayer player, BellShard shard) {
        WardenData data = WardenData.get(player);
        boolean fresh = data.shards().find(shard);
        ResonanceManager.giveXp(player, fresh ? FOUND_XP : DUPLICATE_XP);
        if (!fresh) {
            player.displayClientMessage(Component.translatable("message.bellwardens.shard_known", shard.promise()), true);
            return;
        }
        data.markDirty();
        RingOptions.send(player.serverLevel(), player.position(), shard.color(), 5);
        player.sendSystemMessage(Component.translatable("message.bellwardens.shard_found", shard.promise(), data.shards().found().size()));
        if (data.shards().isWhole()) {
            player.sendSystemMessage(Component.translatable("message.bellwardens.bell_whole"));
            RingOptions.send(player.serverLevel(), player.position(), RingOptions.AMBER, 16);
            player.level().playSound(null, player.blockPosition(), ModSounds.SHARD_WHOLE.get(), SoundSource.PLAYERS, 2, 1);
        } else {
            player.level().playSound(null, player.blockPosition(), ModSounds.SHARD_FIND.get(), SoundSource.PLAYERS, 1, 1);
        }
    }

    /** Надіває або знімає уламок. Як і слово, це роблять лише біля дзвона. */
    public static boolean change(ServerPlayer player, BellShard shard, boolean wear) {
        ShardBook book = WardenData.get(player).shards();
        if (!player.isAlive() || player.isSpectator() || !book.found().contains(shard) || book.wears(shard) == wear) {
            return false;
        }
        if (VowManager.findBell(player) == null) {
            return refuse(player, Component.translatable("message.bellwardens.shard_bell"));
        }
        if (wear && book.worn().size() >= slots(player)) {
            return refuse(player, Component.translatable("message.bellwardens.shard_full", slots(player)));
        }
        book.put(shard, wear);
        player.level().playSound(null, player.blockPosition(), ModSounds.SHARD_WEAR.get(), SoundSource.PLAYERS, 1, wear ? 1 : 0.75f);
        refresh(player);
        return true;
    }

    /** Знімає зайве, якщо місць поменшало, і оновлює атрибути. */
    public static void refresh(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        ShardBook book = data.shards();
        List<BellShard> worn = List.copyOf(book.worn());
        for (int i = slots(player); i < worn.size(); i++) {
            book.put(worn.get(i), false);
        }
        ShardGifts.apply(player, book);
        data.markDirty();
    }

    private static boolean refuse(ServerPlayer player, Component reason) {
        player.displayClientMessage(reason, true);
        return false;
    }
}
