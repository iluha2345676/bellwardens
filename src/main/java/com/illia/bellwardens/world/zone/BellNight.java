package com.illia.bellwardens.world.zone;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.network.WorldTitlePayload;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.VillageDread;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ніч без дзвонів. Голос сільського дзвона сховався в чотирьох вовняних клубках, і село перестало його чути. Люди встають
 * уві сні й ідуть з домівок туди, звідки їх кличе забута обіцянка. Їх можна будити, а щоб усе скінчити, треба розмотати
 * чотири дзвони й ударити в сільський. Ніхто не гине: хто дійшов до краю, той стоїть там до ранку, і село боїться більше.
 */
public final class BellNight {
    private static final String FROZEN = "BellwardensDreaming";
    private static final int CALLED_AT_ONCE = 3;
    private static final int CALL_PERIOD = 200;
    private static final int EDGE = 5;
    private static final int REST = 1200;
    private static final int FEARFUL = 50;
    private static final int HEARING = 96;

    private final Set<UUID> dreamers = new LinkedHashSet<>();
    private final Set<UUID> lost = new LinkedHashSet<>();
    /** Кого вже будили: до цього часу їх не кличуть знову. */
    private final Map<UUID, Long> awake = new HashMap<>();
    private int woken;

    public int dreaming() {
        return dreamers.size();
    }

    public int lost() {
        return lost.size();
    }

    public int woken() {
        return woken;
    }

    // --- Початок ---

    /** Щовечора налякане село може втратити голос свого дзвона. */
    static void dusk(ServerLevel level) {
        long time = level.getDayTime() % 24000;
        if (time < 12800 || time >= 12820 || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            BlockPos village = VillageDread.villageAt(level, player.blockPosition());
            if (village != null && VillageDread.of(level).at(village) >= FEARFUL && QuietZones.of(level).nightNear(village, 128) == null
                    && level.random.nextDouble() < ServerConfig.BELL_NIGHT_CHANCE.get()) {
                start(level, player.blockPosition());
            }
        }
    }

    /** Починає ніч у селі поблизу точки. Повертає null, якщо немає села або дзвона. */
    public static QuietZone start(ServerLevel level, BlockPos near) {
        BlockPos bell = level.getPoiManager().findClosest(type -> type.is(PoiTypes.MEETING), near, 48, PoiManager.Occupancy.ANY).orElse(null);
        BlockPos village = bell == null ? null : VillageDread.villageAt(level, bell);
        if (village == null || QuietZones.of(level).nightNear(bell, 128) != null) {
            return null;
        }
        float dread = VillageDread.of(level).visit(village, level.getDayTime() / 24000);
        long left = 23200 - level.getDayTime() % 24000;
        QuietZone zone = QuietZones.of(level).add(QuietZone.night(bell, 1 + (int) (dread / 34), level.getGameTime() + (left < 2400 ? 9600 : left)));
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(bell, HEARING)) {
                PacketDistributor.sendToPlayer(player, new WorldTitlePayload(WorldTitlePayload.Kind.NIGHT));
            }
        }
        level.playSound(null, bell, ModSounds.BELL_NIGHT_FALL.get(), SoundSource.AMBIENT, 4, 1);
        return zone;
    }

    // --- Сни ---

    void tick(ServerLevel level, QuietZone zone) {
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        List<Villager> people = people(level, zone);
        if (level.getGameTime() % CALL_PERIOD == 0 && dreamers.size() < CALLED_AT_ONCE && zone.freed() < zone.bells()) {
            people.stream().filter(villager -> canCall(level, villager)).findAny().ifPresent(villager -> call(level, villager));
        }
        for (Villager villager : people) {
            if (dreamers.contains(villager.getUUID())) {
                walk(level, zone, villager);
            } else if (lost.contains(villager.getUUID())) {
                level.sendParticles(ModParticles.LINT.get(), villager.getX(), villager.getY(0.6), villager.getZ(), 3, 0.3, 0.4, 0.3, 0.01);
            }
        }
    }

    private boolean canCall(ServerLevel level, Villager villager) {
        return !dreamers.contains(villager.getUUID()) && !lost.contains(villager.getUUID()) && !villager.isPassenger()
                && awake.getOrDefault(villager.getUUID(), 0L) < level.getGameTime();
    }

    private static List<Villager> people(ServerLevel level, QuietZone zone) {
        return level.getEntitiesOfClass(Villager.class, new AABB(zone.center()).inflate(zone.fullRadius() + 24, 40, zone.fullRadius() + 24), LivingEntity::isAlive);
    }

    /** Кличе одну людину: вона встає й іде, не прокидаючись. */
    public void call(ServerLevel level, Villager villager) {
        dreamers.add(villager.getUUID());
        level.playSound(null, villager.blockPosition(), ModSounds.WORD_WHISPER.get(), SoundSource.NEUTRAL, 1.4f, 0.8f);
    }

    public boolean isDreaming(Villager villager) {
        return dreamers.contains(villager.getUUID());
    }

    private void walk(ServerLevel level, QuietZone zone, Villager villager) {
        if (villager.isSleeping()) {
            villager.stopSleeping();
        }
        // Уві сні людина не думає ні про роботу, ні про дім. Коли прокинеться, усе згадає.
        villager.getBrain().stopAll(level, villager);
        villager.getBrain().removeAllBehaviors();
        Vec3 way = villager.position().subtract(Vec3.atBottomCenterOf(zone.center())).multiply(1, 0, 1);
        if (way.length() > zone.fullRadius() - EDGE) {
            lose(level, villager);
            return;
        }
        level.sendParticles(ParticleTypes.CLOUD, villager.getX(), villager.getY() + 2.3, villager.getZ(), 1, 0.05, 0.05, 0.05, 0);
        Vec3 out = way.lengthSqr() < 1 ? new Vec3(1, 0, 0).yRot(villager.getId()) : way.normalize();
        // Довгу дорогу долають частинами: спершу до краю навпростець, а якщо шляху немає, то хоч на кілька кроків.
        if (!go(level, villager, Vec3.atBottomCenterOf(zone.center()).add(out.scale(zone.fullRadius())))) {
            go(level, villager, villager.position().add(out.yRot((level.random.nextFloat() - 0.5f) * 2).scale(10)));
        }
    }

    private static boolean go(ServerLevel level, Villager villager, Vec3 to) {
        BlockPos ground = ZoneSettler.ground(level, Mth.floor(to.x), Mth.floor(to.z));
        return villager.getNavigation().moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0.45);
    }

    /** Людина дійшла до краю й завмерла. Тепер її розбудить лише дзвін або ранок. */
    private void lose(ServerLevel level, Villager villager) {
        dreamers.remove(villager.getUUID());
        lost.add(villager.getUUID());
        villager.getNavigation().stop();
        villager.setNoAi(true);
        villager.getPersistentData().putBoolean(FROZEN, true);
        level.playSound(null, villager.blockPosition(), ModSounds.ZONE_LOSE.get(), SoundSource.NEUTRAL, 1.6f, 1);
    }

    /** Гравець торкнувся плеча: людина прокидається. */
    public boolean wake(ServerPlayer player, Villager villager) {
        if (!dreamers.remove(villager.getUUID())) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        woken++;
        awake.put(villager.getUUID(), level.getGameTime() + REST);
        release(level, villager);
        level.playSound(null, villager.blockPosition(), ModSounds.FOLK_WAKE.get(), SoundSource.NEUTRAL, 1, 0.9f + 0.2f * level.random.nextFloat());
        level.sendParticles(ModParticles.NOTCH.get(), villager.getX(), villager.getY(1), villager.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
        player.displayClientMessage(Component.translatable("message.bellwardens.night_woken", woken), true);
        ResonanceManager.giveXp(player, 10);
        return true;
    }

    // --- Кінець ---

    /** Удар у сільський дзвін під час ночі. Повертає true, якщо ніч скінчилася. */
    public static boolean ring(ServerPlayer player, QuietZone zone) {
        if (zone.freed() < zone.bells()) {
            player.displayClientMessage(Component.translatable("message.bellwardens.night_mute", zone.freed(), zone.bells()), true);
            return false;
        }
        zone.night().finish(player.serverLevel(), zone, true);
        QuietZones.of(player.serverLevel()).end(player.serverLevel(), zone);
        return true;
    }

    /** Завершує ніч: усі прокидаються, село заспокоюється або боїться ще більше. */
    public void finish(ServerLevel level, QuietZone zone, boolean won) {
        for (Villager villager : people(level, zone)) {
            if (dreamers.contains(villager.getUUID()) || lost.contains(villager.getUUID())) {
                release(level, villager);
            }
        }
        VillageDread.of(level).change(zone.center(), won ? -45 : 8 + 4 * lost.size());
        for (ServerPlayer player : level.players()) {
            if (!player.blockPosition().closerThan(zone.center(), HEARING)) {
                continue;
            }
            PacketDistributor.sendToPlayer(player, new WorldTitlePayload(won ? WorldTitlePayload.Kind.NIGHT_WON : WorldTitlePayload.Kind.NIGHT_LOST));
            player.sendSystemMessage(Component.translatable(won ? "message.bellwardens.night_won" : "message.bellwardens.night_lost", woken, lost.size()));
            if (won) {
                ResonanceManager.giveXp(player, 120 + 60 * zone.tier() + 10 * Math.max(0, 8 - lost.size()));
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.BELL_BRONZE_INGOT.get(), 3 + 2 * zone.tier()));
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.EMERALD, Math.min(64, 4 + woken)));
            }
        }
        if (won) {
            level.playSound(null, zone.center(), ModSounds.BELL_NIGHT_DAWN.get(), SoundSource.AMBIENT, 4, 1);
        }
        dreamers.clear();
        lost.clear();
    }

    private static void release(ServerLevel level, Villager villager) {
        villager.getPersistentData().remove(FROZEN);
        villager.setNoAi(false);
        villager.getNavigation().stop();
        villager.refreshBrain(level);
    }

    /** Людина могла завмерти в ділянці, якої вранці ніхто не бачив. */
    static void restore(ServerLevel level, Villager villager) {
        if (villager.getPersistentData().getBoolean(FROZEN) && QuietZones.of(level).nightNear(villager.blockPosition(), 128) == null) {
            villager.getPersistentData().remove(FROZEN);
            villager.setNoAi(false);
        }
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Woken", woken);
        tag.put("Dreamers", list(dreamers));
        tag.put("Lost", list(lost));
        return tag;
    }

    private static ListTag list(Set<UUID> ids) {
        ListTag list = new ListTag();
        ids.forEach(id -> list.add(NbtUtils.createUUID(id)));
        return list;
    }

    static BellNight load(CompoundTag tag) {
        BellNight night = new BellNight();
        night.woken = tag.getInt("Woken");
        tag.getList("Dreamers", Tag.TAG_INT_ARRAY).forEach(id -> night.dreamers.add(NbtUtils.loadUUID(id)));
        tag.getList("Lost", Tag.TAG_INT_ARRAY).forEach(id -> night.lost.add(NbtUtils.loadUUID(id)));
        return night;
    }
}
