package com.illia.bellwardens.quest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.network.SyncQuestsPayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.VillageDread;
import com.illia.bellwardens.world.zone.QuietZone;
import com.illia.bellwardens.world.zone.QuietZones;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;

/** Прохання: що сьогодні на стіні, де знайти тихе місце, як рахується діло й чим дякують. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class QuestManager {
    private static final int OFFERS = 3;
    private static final int NEAREST = 70;
    private static final int FARTHEST = 120;
    private static final int LIFETIME = 72000;
    private static final int[] EXPERIENCE = {45, 100, 200, 350, 560};
    /** За кожне п'яте прохання дається очко навичок. */
    public static final int MILESTONE = 5;
    private static final double TALK = 16;

    private QuestManager() {}

    public static int experience(QuestKind kind, int tier) {
        float share = kind == QuestKind.GUIDE ? 1.2f : kind == QuestKind.FIND ? 0.9f : 1;
        return Math.round(EXPERIENCE[Mth.clamp(tier, 1, EXPERIENCE.length) - 1] * share);
    }

    /** Найважче прохання, яке довірять дзвонареві цього рангу. */
    public static int trust(Player player) {
        return WardenData.get(player).rank().ordinal() + 1;
    }

    private static long today(ServerPlayer player) {
        return player.level().getDayTime() / 24000;
    }

    /** Що висить сьогодні на цій стіні для цього гравця. Щодня й на кожній стіні різне. */
    public static List<Offer> offers(ServerPlayer player, BlockPos source) {
        long day = today(player);
        RandomSource random = RandomSource.create(source.asLong() * 31 + day * 7919 + player.getUUID().getLeastSignificantBits());
        List<QuestKind> kinds = new ArrayList<>(List.of(QuestKind.values()));
        int trust = trust(player);
        List<Offer> result = new ArrayList<>();
        for (int i = 0; i < OFFERS; i++) {
            QuestKind kind = kinds.remove(random.nextInt(kinds.size()));
            int tier = i == 0 ? Math.max(1, trust - 1) : i == 1 ? trust : 1 + random.nextInt(trust);
            result.add(new Offer(kind, tier, random.nextInt(QuestKind.STORIES), QuestLog.get(player).isTaken(day, number(source, i))));
        }
        return result;
    }

    private static long number(BlockPos source, int index) {
        return source.asLong() * OFFERS + index;
    }

    /** Бере прохання зі стіни. Повертає причину відмови або null. */
    public static Component accept(ServerPlayer player, BlockPos source, int index) {
        List<Offer> offers = offers(player, source);
        if (index < 0 || index >= offers.size() || offers.get(index).taken()) {
            return Component.translatable("message.bellwardens.quest_gone");
        }
        Offer offer = offers.get(index);
        Component refusal = begin(player, source, offer.kind(), offer.tier(), offer.story());
        if (refusal == null) {
            QuestLog.get(player).take(today(player), number(source, index));
        }
        return refusal;
    }

    public static Component begin(ServerPlayer player, BlockPos source, QuestKind kind, int tier, int story) {
        ServerLevel level = player.serverLevel();
        if (QuestLog.get(player).active() != null) {
            return Component.translatable("message.bellwardens.quest_busy");
        }
        if (kind == QuestKind.HUSH && level.getDifficulty() == Difficulty.PEACEFUL) {
            return Component.translatable("message.bellwardens.quest_peaceful");
        }
        BlockPos place = level.dimension() == Level.OVERWORLD ? place(level, source) : null;
        if (place == null) {
            return Component.translatable("message.bellwardens.quest_nowhere");
        }
        QuietZone zone = QuietZones.of(level).add(QuietZone.request(place, kind, tier, level.getGameTime() + LIFETIME));
        QuestLog.get(player).setActive(new Request(kind, tier, story, source, place, zone.id(), 0, false));
        player.playNotifySound(ModSounds.QUEST_TAKE.get(), SoundSource.PLAYERS, 0.8f, 1);
        player.displayClientMessage(Component.translatable("message.bellwardens.quest_taken", kind.displayName()), true);
        sync(player);
        return null;
    }

    /** Суха місцина неподалік. Висоту рахує генератор, тому ділянка може бути ще не створена. */
    private static BlockPos place(ServerLevel level, BlockPos source) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState state = level.getChunkSource().randomState();
        for (int tries = 0; tries < 40; tries++) {
            double angle = level.random.nextDouble() * Mth.TWO_PI;
            double distance = Mth.lerp(level.random.nextDouble(), NEAREST, FARTHEST);
            int x = source.getX() + (int) (Math.cos(angle) * distance);
            int z = source.getZ() + (int) (Math.sin(angle) * distance);
            int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, state);
            int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
            BlockPos pos = new BlockPos(x, surface, z);
            if (surface == floor && Math.abs(surface - source.getY()) < 40 && level.getWorldBorder().isWithinBounds(pos)) {
                return pos;
            }
        }
        return null;
    }

    // --- Хід справи ---

    private static void advance(ServerLevel level, UUID zone) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            Request request = QuestLog.get(player).active();
            if (request == null || request.done() || !request.zone().equals(zone)) {
                continue;
            }
            Request next = request.advanced();
            QuestLog.get(player).setActive(next);
            sync(player);
            player.playNotifySound(ModSounds.QUEST_STEP.get(), SoundSource.PLAYERS, 0.9f, next.done() ? 1.2f : 1);
            if (next.done()) {
                player.displayClientMessage(Component.translatable("message.bellwardens.quest_return"), false);
                lift(level, zone);
            }
        }
    }

    private static void lift(ServerLevel level, UUID id) {
        QuietZone zone = QuietZones.of(level).get(id);
        if (zone != null) {
            QuietZones.of(level).end(level, zone);
        }
    }

    public static void onQuieted(ServerLevel level, QuietZone zone) {
        if (zone.quest() == QuestKind.HUSH) {
            advance(level, zone.id());
        }
    }

    public static void onFreed(ServerLevel level, QuietZone zone) {
        if (zone.quest() == QuestKind.UNWRAP) {
            advance(level, zone.id());
        }
    }

    /** Загублену річ знайдено в клунку. */
    public static void onFound(ServerLevel level, UUID zone) {
        advance(level, zone);
    }

    /** Людину доведено додому: дякують одразу, без повернення до стіни. */
    public static void onGuided(ServerLevel level, ServerPlayer player, UUID zone) {
        Request request = QuestLog.get(player).active();
        if (request != null && request.zone().equals(zone)) {
            thank(player, request);
            lift(level, zone);
        }
    }

    /** Віддає виконане прохання. Повертає true, якщо було що віддавати. */
    public static boolean turnIn(ServerPlayer player) {
        Request request = QuestLog.get(player).active();
        if (request == null || !request.done()) {
            return false;
        }
        if (request.kind() == QuestKind.FIND && !takeKeepsake(player, request.story())) {
            player.displayClientMessage(Component.translatable("message.bellwardens.quest_no_item"), false);
            return false;
        }
        thank(player, request);
        return true;
    }

    private static boolean takeKeepsake(ServerPlayer player, int story) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.KEEPSAKES.get(story).get())) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void thank(ServerPlayer player, Request request) {
        QuestLog log = QuestLog.get(player);
        log.setActive(null);
        int done = log.addDone();
        ResonanceManager.giveXp(player, request.experience());
        rewards(request, player.getRandom()).forEach(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
        VillageDread.of(player.serverLevel()).change(player.blockPosition(), -10);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.QUEST_DONE.get(), SoundSource.PLAYERS, 1, 1);
        RingOptions.send(player.serverLevel(), player.position(), RingOptions.AMBER, 6);
        player.sendSystemMessage(Component.translatable("message.bellwardens.quest_done", request.kind().displayName(), request.experience()));
        if (done % MILESTONE == 0) {
            WardenData.get(player).addSkillPoints(1);
            player.sendSystemMessage(Component.translatable("message.bellwardens.quest_milestone", done));
        }
        sync(player);
    }

    /** Дякують дзвінцем і смарагдами, далі бронзою, а за важкі прохання інколи й нагадуванням, яке кличе боса. */
    private static List<ItemStack> rewards(Request request, RandomSource random) {
        int tier = request.tier();
        List<ItemStack> result = new ArrayList<>();
        result.add(new ItemStack(ModItems.RAW_CHIME.get(), 1 + tier));
        result.add(new ItemStack(Items.EMERALD, 1 + 2 * tier));
        if (tier >= 2) {
            result.add(new ItemStack(ModItems.BELL_BRONZE_INGOT.get(), tier));
        }
        if (tier >= 3 && random.nextFloat() < 0.35f) {
            // Мовчальника кличуть лише ті, кому довіряють найважче.
            PromiseKind[] kinds = PromiseKind.values();
            result.add(new ItemStack(ModItems.REMINDERS.get(kinds[random.nextInt(tier < 4 ? kinds.length - 1 : kinds.length)]).get()));
        }
        return result;
    }

    /** Для випробувань: справу зроблено, лишилося повернутися до того, хто просив. */
    public static boolean complete(ServerPlayer player) {
        Request request = QuestLog.get(player).active();
        if (request == null || request.done()) {
            return false;
        }
        if (request.kind() == QuestKind.FIND) {
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.KEEPSAKES.get(request.story()).get()));
        }
        while (!QuestLog.get(player).active().done()) {
            advance(player.server.overworld(), request.zone());
        }
        return true;
    }

    /** Прохання знято: гравець передумав, запізнився або не вберіг того, кого вів. */
    public static void drop(ServerPlayer player, Component reason) {
        Request request = QuestLog.get(player).active();
        if (request == null) {
            return;
        }
        QuestLog.get(player).setActive(null);
        lift(player.server.overworld(), request.zone());
        player.displayClientMessage(reason, false);
        sync(player);
    }

    /** Чи стоїть гравець біля того, з ким говорить: ця перевірка захищає від чужих пакетів. */
    public static boolean isNear(ServerPlayer player, BlockPos source) {
        return player.blockPosition().closerThan(source, TALK);
    }

    // --- Події гравця ---

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncQuestsPayload(QuestLog.get(player)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    /** Тиша могла розійтися сама, коли минуло три доби. Тоді прохання вже не виконати. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 40 == 0) {
            Request request = QuestLog.get(player).active();
            if (request != null && !request.done() && QuietZones.of(player.server.overworld()).get(request.zone()) == null) {
                drop(player, Component.translatable("message.bellwardens.quest_late"));
            }
        }
    }
}
