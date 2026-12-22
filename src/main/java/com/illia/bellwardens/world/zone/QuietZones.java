package com.illia.bellwardens.world.zone;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.folk.MuffledBellEntity;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.network.ZoneStatePayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Усі тихі зони світу: заселяє їх, коли підходить гравець, рахує гомін, прибирає по собі. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class QuietZones extends SavedData {
    private static final String FILE = "bellwardens_quiet_zones";
    /** Мітка в даних істоти: якій тиші вона належить. */
    private static final String TAG = "BellwardensZone";
    private static final int WAKE = 60;
    private static final int VIEW = 48;
    private static final float FADE = 3;

    private final List<QuietZone> zones = new ArrayList<>();

    public static QuietZones of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(QuietZones::new, QuietZones::load), FILE);
    }

    public QuietZone get(UUID id) {
        return zones.stream().filter(zone -> zone.id().equals(id)).findFirst().orElse(null);
    }

    /** Тиха зона в цій точці або null. */
    public QuietZone at(Vec3 point) {
        return zones.stream().filter(zone -> zone.covers(point)).findFirst().orElse(null);
    }

    /** Ніч без дзвонів, що триває неподалік, або null. */
    public QuietZone nightNear(BlockPos pos, double distance) {
        return zones.stream().filter(zone -> zone.origin() == QuietZone.Origin.NIGHT && zone.center().distSqr(pos) < distance * distance).findFirst().orElse(null);
    }

    public QuietZone add(QuietZone zone) {
        zones.add(zone);
        setDirty();
        return zone;
    }

    // --- Кому належить істота ---

    public static void tie(Entity entity, QuietZone zone) {
        entity.getPersistentData().putUUID(TAG, zone.id());
    }

    public static UUID zoneOf(Entity entity) {
        return entity.getPersistentData().hasUUID(TAG) ? entity.getPersistentData().getUUID(TAG) : null;
    }

    // --- Життя зони ---

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            of(level).tick(level);
            if (level.getGameTime() % 20 == 0) {
                BellNight.dusk(level);
            }
        }
    }

    private void tick(ServerLevel level) {
        if (level.getGameTime() % 10 != 0) {
            return;
        }
        for (QuietZone zone : List.copyOf(zones)) {
            visit(level, zone);
            if (zone.isPopulated() && level.getGameTime() % 20 == 0) {
                breathe(level, zone);
            }
        }
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            QuietZone near = player.level() != level ? null : zones.stream().filter(zone -> zone.isPopulated() && flat(player, zone) < zone.radius() + VIEW)
                    .min(Comparator.comparingDouble(zone -> flat(player, zone) - zone.radius())).orElse(null);
            ZoneStatePayload.send(player, near);
        }
    }

    private static double flat(Entity entity, QuietZone zone) {
        return Math.hypot(entity.getX() - zone.center().getX() - 0.5, entity.getZ() - zone.center().getZ() - 0.5);
    }

    private void visit(ServerLevel level, QuietZone zone) {
        if (!zone.isPopulated()) {
            boolean near = level.players().stream().anyMatch(player -> !player.isSpectator() && flat(player, zone) < WAKE);
            int radius = zone.fullRadius();
            if (near && level.hasChunksAt(zone.center().offset(-radius, 0, -radius), zone.center().offset(radius, 0, radius))) {
                ZoneSettler.settle(level, zone);
                setDirty();
            }
        } else if (zone.night() != null) {
            zone.night().tick(level, zone);
        }
        if (level.getGameTime() > zone.ends()) {
            if (zone.night() != null) {
                zone.night().finish(level, zone, false);
            }
            end(level, zone);
        }
    }

    /** Щосекунди: гравці, що біжать, шумлять, а давній гомін потроху влягається. */
    private void breathe(ServerLevel level, QuietZone zone) {
        zone.addNoise(-FADE);
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.isSprinting() && zone.covers(player.position())) {
                noise(player, 7);
            }
        }
        setDirty();
    }

    /** Гравець шумить у тиші. Безголосі шумлять утричі менше, а хто крадеться, той удвічі. */
    public static void noise(ServerPlayer player, float amount) {
        if (player.isCreative() || player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        QuietZones quiet = of(player.serverLevel());
        QuietZone zone = quiet.at(player.position());
        if (zone == null) {
            return;
        }
        float share = (WardenData.get(player).isVoiceless() ? 1 / 3f : 1) * (player.isShiftKeyDown() ? 0.5f : 1);
        if (zone.addNoise(amount * share) && player.level().getDifficulty() != Difficulty.PEACEFUL) {
            ZoneSettler.answer(player, zone);
        }
        quiet.setDirty();
    }

    /** Дзвін розмотано: тиша відступає, а ті, хто в ній ховався, на мить гублять рівновагу. */
    public static void freed(ServerPlayer player, MuffledBellEntity bell) {
        ServerLevel level = player.serverLevel();
        QuietZones quiet = of(level);
        UUID id = zoneOf(bell);
        QuietZone zone = id == null ? null : quiet.get(id);
        if (zone == null) {
            return;
        }
        boolean last = zone.free();
        quiet.setDirty();
        RingOptions.send(level, bell.position(), RingOptions.PATINA, 18);
        for (Unheard unheard : level.getEntitiesOfClass(Unheard.class, bell.getBoundingBox().inflate(14))) {
            unheard.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            unheard.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100));
        }
        ResonanceManager.giveXp(player, 8 + 6 * zone.tier());
        player.displayClientMessage(last && zone.night() != null ? Component.translatable("message.bellwardens.night_ring")
                : Component.translatable("message.bellwardens.bell_freed", zone.freed(), zone.bells()), true);
        QuestManager.onFreed(level, zone);
    }

    /** Нечутого вислухано або здолано. */
    public static void quieted(Unheard unheard) {
        UUID id = zoneOf(unheard);
        if (id != null && unheard.level() instanceof ServerLevel level) {
            QuietZone zone = of(level).get(id);
            if (zone != null) {
                QuestManager.onQuieted(level, zone);
            }
        }
    }

    /** Тиша розходиться, і все, що вона принесла, теж. */
    public void end(ServerLevel level, QuietZone zone) {
        if (!zones.remove(zone)) {
            return;
        }
        setDirty();
        AABB around = new AABB(zone.center()).inflate(zone.fullRadius() + 64, 80, zone.fullRadius() + 64);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, around, each -> zone.id().equals(zoneOf(each)))) {
            if (entity instanceof Unheard unheard && (unheard.isCalm() || unheard.isLeaving() || unheard.isDeadOrDying())) {
                continue;
            }
            level.sendParticles(ModParticles.LINT.get(), entity.getX(), entity.getY(0.5), entity.getZ(), 16, 0.4, 0.5, 0.4, 0.03);
            entity.discard();
        }
        if (zone.isPopulated()) {
            RingOptions.send(level, Vec3.atBottomCenterOf(zone.center()), RingOptions.AMBER, 30);
            level.playSound(null, zone.center(), ModSounds.ZONE_LIFT.get(), SoundSource.AMBIENT, 3, 1);
        }
    }

    // --- Що шумить ---

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            noise(player, 5);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() != player && event.getNewDamage() > 0) {
            noise(player, 4);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            noise(player, 6);
        }
    }

    /** Тиші вже немає, а її мешканець завантажився з диска: йому тут більше нічого робити. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || !event.loadedFromDisk()) {
            return;
        }
        if (event.getEntity() instanceof Villager villager) {
            BellNight.restore(level, villager);
        }
        UUID id = zoneOf(event.getEntity());
        if (id != null && of(level).get(id) == null) {
            event.setCanceled(true);
        }
    }

    private static QuietZones load(CompoundTag tag, HolderLookup.Provider registries) {
        QuietZones result = new QuietZones();
        for (Tag each : tag.getList("Zones", Tag.TAG_COMPOUND)) {
            result.zones.add(QuietZone.load((CompoundTag) each));
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        zones.forEach(zone -> list.add(zone.save()));
        tag.put("Zones", list);
        return tag;
    }
}
