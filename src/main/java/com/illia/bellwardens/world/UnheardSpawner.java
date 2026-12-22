package com.illia.bellwardens.world;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.entity.unheard.UnheardRank;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.zone.BellNight;
import com.illia.bellwardens.world.zone.QuietZone;
import com.illia.bellwardens.world.zone.QuietZones;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Поява Нечутих: уночі біля наляканих сіл їх більше й вони важчі, а в глушині трапляються лише найтихіші. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class UnheardSpawner {
    private static final int PERIOD = 200;
    private static final int NEAR = 18;
    private static final int FAR = 34;
    private static final int DEEP_LEVEL = 20;
    private static final long DUSK = 11800;
    private static final long DEEP_NIGHT = 14500;

    private UnheardSpawner() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % PERIOD != 0
                || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator()) {
                visit(level, player);
            }
        }
    }

    private static void visit(ServerLevel level, ServerPlayer player) {
        VillageDread dread = VillageDread.of(level);
        BlockPos village = VillageDread.villageAt(level, player.blockPosition());
        float fear = village == null ? 0 : dread.visit(village, level.getDayTime() / 24000);
        if (level.isDay()) {
            return;
        }
        double chance = (village == null ? 0.08 : 0.2 + 0.006 * fear) * ServerConfig.UNHEARD_SPAWN_RATE.get();
        int limit = village == null ? 2 : 4 + (int) (fear / 14);
        int present = level.getEntitiesOfClass(Unheard.class, player.getBoundingBox().inflate(64)).size();
        if (present < limit && level.random.nextDouble() < chance) {
            appear(level, player, pick(level.random, village != null, fear, WardenData.get(player).level()));
        }
    }

    /** Хто саме прийде. Ранг росте зі страхом, а Глибінь чекає ще й на досвідченого дзвонаря. */
    public static UnheardKind pick(RandomSource random, boolean village, float fear, int level) {
        int heaviest = !village ? 1 : Math.min(4, (int) (fear / 20) + (level >= 10 ? 1 : 0));
        if (level < DEEP_LEVEL || fear < 70) {
            heaviest = Math.min(heaviest, UnheardRank.ROAR.ordinal());
        }
        // Важкі приходять рідше: кожен наступний ранг удвічі.
        int rank = 0;
        while (rank < heaviest && random.nextFloat() < 0.5f) {
            rank++;
        }
        UnheardRank chosen = UnheardRank.values()[rank];
        List<UnheardKind> kinds = Stream.of(UnheardKind.values()).filter(kind -> kind.rank() == chosen).toList();
        return kinds.get(random.nextInt(kinds.size()));
    }

    /** Тихі приходять гуртом, важкі поодинці. Повертає, скількох викликано. */
    public static int appear(ServerLevel level, ServerPlayer player, UnheardKind kind) {
        int group = kind.rank() == UnheardRank.WHISPER ? 2 + level.random.nextInt(2) : 1;
        int made = 0;
        BlockPos spot = null;
        for (int tries = 0; tries < 24 && spot == null; tries++) {
            double angle = level.random.nextDouble() * Mth.TWO_PI;
            double distance = Mth.lerp(level.random.nextDouble(), NEAR, FAR);
            spot = free(level, kind, BlockPos.containing(player.getX() + Math.cos(angle) * distance, player.getY(), player.getZ() + Math.sin(angle) * distance));
        }
        for (int i = 0; i < group && spot != null; i++) {
            BlockPos place = i == 0 ? spot : free(level, kind, spot.offset(level.random.nextInt(5) - 2, 0, level.random.nextInt(5) - 2));
            if (place != null && ModEntities.UNHEARD.get(kind).get().spawn(level, place, MobSpawnType.EVENT) != null) {
                made++;
            }
        }
        if (made > 0) {
            level.playSound(null, spot, ModSounds.WORD_RISE.get(), SoundSource.HOSTILE, 0.8f + 0.3f * kind.rank().ordinal(), 1.2f - 0.1f * kind.rank().ordinal());
        }
        return made;
    }

    /** Темне місце на поверхні, де істота поміститься. */
    private static BlockPos free(ServerLevel level, UnheardKind kind, BlockPos near) {
        if (!level.isLoaded(near)) {
            return null;
        }
        double ground = Targets.surface(level, near.getX() + 0.5, near.getY(), near.getZ() + 0.5, 12, 24);
        if (Double.isNaN(ground)) {
            return null;
        }
        BlockPos pos = BlockPos.containing(near.getX() + 0.5, ground + 0.01, near.getZ() + 0.5);
        boolean dark = level.getBrightness(LightLayer.BLOCK, pos) < 6;
        boolean open = level.noCollision(ModEntities.UNHEARD.get(kind).get().getSpawnAABB(pos.getX() + 0.5, ground, pos.getZ() + 0.5));
        return dark && open && level.getFluidState(pos).isEmpty() ? pos : null;
    }

    // --- Що лякає й заспокоює село ---

    @SubscribeEvent
    public static void onVillagerHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Villager villager && villager.level() instanceof ServerLevel level && event.getNewDamage() > 0) {
            VillageDread.of(level).change(villager.blockPosition(), villager.isDeadOrDying() ? 18 : 3);
        }
    }

    /** Дотик до сплячого: людина прокидається, а торгувати посеред ночі ніхто не буде. */
    @SubscribeEvent
    public static void onTouch(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof Villager villager && event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND) {
            QuietZone night = QuietZones.of(player.serverLevel()).nightNear(villager.blockPosition(), 96);
            if (night != null && night.night().wake(player, villager)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    /** Дзвін на смерку: село знає, що його бережуть. */
    @SubscribeEvent
    public static void onBell(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND || player.isSecondaryUseActive()
                || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BellBlock)) {
            return;
        }
        QuietZone night = QuietZones.of(player.serverLevel()).nightNear(event.getPos(), 16);
        if (night == null) {
            ring(player, event.getPos());
        } else if (!BellNight.ring(player, night)) {
            // Дзвін, що втратив голос, не дзвонить, поки його не повернуть.
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** Повертає true, якщо дзвін справді заспокоїв село. */
    public static boolean ring(ServerPlayer player, BlockPos bell) {
        ServerLevel level = player.serverLevel();
        BlockPos village = VillageDread.villageAt(level, bell);
        if (village == null) {
            return false;
        }
        VillageDread dread = VillageDread.of(level);
        long time = level.getDayTime() % 24000;
        dread.visit(village, level.getDayTime() / 24000);
        boolean heard = time >= DUSK && time <= DEEP_NIGHT && dread.ring(village, level.getDayTime() / 24000);
        player.displayClientMessage(Component.translatable(heard ? "message.bellwardens.dread_ring" : "message.bellwardens.dread",
                VillageDread.mood(dread.at(village))), true);
        if (heard) {
            RingOptions.send(level, Vec3.atBottomCenterOf(bell), RingOptions.AMBER, 24);
            ResonanceManager.giveXp(player, 10);
        }
        return heard;
    }
}
