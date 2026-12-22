package com.illia.bellwardens.expanse;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.boss.GreatPromise;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Веде всі відкриті обшири босів. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class BossArenas {
    private static final List<BossArena> ACTIVE = new ArrayList<>();

    private BossArenas() {}

    /** Відкриває обшир навколо боса. Якщо вимір прибрав датапак, бій просто триває на місці. */
    public static BossArena open(GreatPromise boss) {
        ServerLevel level = ExpanseDimension.level(boss.getServer());
        if (level == null || boss.level() == level) {
            return null;
        }
        BossArena arena = new BossArena(boss, level);
        ACTIVE.add(arena);
        return arena;
    }

    /** Відкриває обшир ще раз, якщо бос у другому або третьому розділі опинився без нього. */
    public static void reopen(GreatPromise boss) {
        if (!ExpanseDimension.is(boss.level()) && ACTIVE.stream().noneMatch(arena -> arena.belongsTo(boss))) {
            open(boss);
        }
    }

    /** Обшир боса, усередині якого перебуває істота, або null. */
    public static BossArena at(Entity entity) {
        if (!ExpanseDimension.is(entity.level())) {
            return null;
        }
        for (BossArena arena : ACTIVE) {
            if (!arena.isClosed() && arena.contains(entity)) {
                return arena;
            }
        }
        return null;
    }

    static void tick() {
        for (BossArena arena : List.copyOf(ACTIVE)) {
            if (!arena.isClosed()) {
                arena.tick();
            }
        }
        ACTIVE.removeIf(BossArena::isClosed);
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void closeAll() {
        ACTIVE.forEach(BossArena::close);
        ACTIVE.clear();
    }

    /** Важелі й дзвони в обширі є частиною бою. */
    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        BossArena arena = at(player);
        if (arena != null) {
            use(arena, player, event.getPos());
        }
    }

    public static boolean use(BossArena arena, ServerPlayer player, BlockPos pos) {
        return arena.level().getEntitiesOfClass(GreatPromise.class, ExpanseDimension.bounds(arena.center())).stream()
                .anyMatch(boss -> boss.isAlive() && boss.onUse(arena, player, pos));
    }
}
