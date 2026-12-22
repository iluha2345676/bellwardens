package com.illia.bellwardens.entity.folk;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.network.OpenTalkPayload;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.registry.ModBlocks;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.Wayfinder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/** Розмова: сервер відкриває екран, а тоді виконує те, про що домовилися. */
public final class Talk {
    public enum Action { TAKE, TURN_IN, BARTER, REST, WAY, DROP }

    private static final int REST_PAUSE = 2400;

    private Talk() {}

    private static boolean hasRequests(FolkKind kind) {
        return kind == null || kind.offers(FolkKind.Service.REQUESTS);
    }

    /** Відкриває розмову. Без людини (kind дорівнює null) це стіна прохань. */
    public static void open(ServerPlayer player, FolkKind kind, BlockPos source) {
        PacketDistributor.sendToPlayer(player, new OpenTalkPayload(Optional.ofNullable(kind), source, hasRequests(kind) ? QuestManager.offers(player, source) : List.of()));
    }

    public static void act(ServerPlayer player, FolkKind kind, BlockPos source, Action action, int index) {
        if (action == Action.DROP) {
            QuestManager.drop(player, Component.translatable("message.bellwardens.quest_dropped"));
            return;
        }
        if (!isThere(player, kind, source)) {
            return;
        }
        switch (action) {
            case TAKE -> {
                Component refusal = hasRequests(kind) ? QuestManager.accept(player, source, index) : null;
                if (refusal != null) {
                    player.displayClientMessage(refusal, false);
                }
            }
            case TURN_IN -> {
                if (hasRequests(kind)) {
                    QuestManager.turnIn(player);
                }
            }
            case BARTER -> {
                List<Barter> barters = kind == null ? List.of() : Barter.of(kind);
                if (index >= 0 && index < barters.size() && barters.get(index).trade(player)) {
                    player.playNotifySound(ModSounds.FOLK_TRADE.get(), SoundSource.NEUTRAL, 0.8f, 1);
                }
            }
            case REST -> {
                if (kind != null && kind.offers(FolkKind.Service.REST)) {
                    rest(player);
                }
            }
            case WAY -> {
                if (kind != null && kind.offers(FolkKind.Service.WAY)) {
                    way(player);
                }
            }
            default -> { }
        }
    }

    private static boolean isThere(ServerPlayer player, FolkKind kind, BlockPos source) {
        if (!QuestManager.isNear(player, source)) {
            return false;
        }
        return kind == null ? player.level().getBlockState(source).is(ModBlocks.REQUEST_BOARD.get())
                : !player.level().getEntitiesOfClass(FolkEntity.class, player.getBoundingBox().inflate(16), folk -> folk.kind() == kind && folk.isAlive()).isEmpty();
    }

    /** Чай із медом біля вовняних мотків: сили повертаються, а виснаження минає. */
    private static void rest(ServerPlayer player) {
        if (!QuestLog.get(player).rest(player.level().getGameTime(), REST_PAUSE)) {
            player.displayClientMessage(Component.translatable("message.bellwardens.rest_later"), false);
            return;
        }
        player.setHealth(player.getMaxHealth());
        player.getFoodData().eat(8, 0.8f);
        ResonanceManager.clearExhaustion(player);
        WardenData.get(player).setEnergy(WardenData.get(player).maxEnergy());
        WardenData.get(player).relieveBurnout(1200);
        player.playNotifySound(ModSounds.FOLK_REST.get(), SoundSource.NEUTRAL, 1, 1);
        player.displayClientMessage(Component.translatable("message.bellwardens.rest"), false);
    }

    /** Пошук далеких місць важкий для сервера, тому питати дорогу можна раз на десять секунд. */
    private static void way(ServerPlayer player) {
        if (player.getCooldowns().isOnCooldown(ModItems.REQUEST_BOARD.get())) {
            return;
        }
        player.getCooldowns().addCooldown(ModItems.REQUEST_BOARD.get(), 200);
        Wayfinder.tell(player);
    }
}
