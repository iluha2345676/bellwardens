package com.illia.bellwardens.world.zone;

import com.illia.bellwardens.entity.folk.BundleEntity;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.entity.unheard.UnheardRank;
import com.illia.bellwardens.quest.QuestKind;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Розставляє в тихій зоні її мешканців: обмотані дзвони, Нечутих і те, заради чого сюди прийшли. */
public final class ZoneSettler {
    private static final int BUNDLES = 4;

    private ZoneSettler() {}

    public static void settle(ServerLevel level, QuietZone zone) {
        zone.settle(ground(level, zone.center().getX(), zone.center().getZ()));
        RandomSource random = level.random;
        float turn = random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < zone.bells(); i++) {
            double angle = turn + Mth.TWO_PI * i / zone.bells();
            place(level, zone, ModEntities.MUFFLED_BELL.get().create(level), spot(level, zone, angle, 0.6 + 0.2 * random.nextDouble()));
        }
        int crowd = zone.quest() == QuestKind.HUSH ? QuestKind.HUSH.goal(zone.tier()) + 1 : 1 + zone.tier() + (zone.night() != null ? 2 : 0);
        for (int i = 0; i < crowd; i++) {
            unheard(level, zone, spot(level, zone, random.nextDouble() * Mth.TWO_PI, 0.3 + 0.5 * random.nextDouble()));
        }
        if (zone.quest() == QuestKind.GUIDE) {
            place(level, zone, ModEntities.STRAY.get().create(level), zone.center());
        } else if (zone.quest() == QuestKind.FIND) {
            int right = random.nextInt(BUNDLES);
            for (int i = 0; i < BUNDLES; i++) {
                BundleEntity bundle = ModEntities.BUNDLE.get().create(level);
                bundle.setKeepsake(i == right);
                place(level, zone, bundle, spot(level, zone, turn + Mth.TWO_PI * (i + 0.5) / BUNDLES, 0.25 + 0.4 * random.nextDouble()));
            }
        }
    }

    /** На гомін приходить ще один Нечутий, просто до того, хто шумів. */
    static void answer(ServerPlayer player, QuietZone zone) {
        ServerLevel level = player.serverLevel();
        double angle = level.random.nextDouble() * Mth.TWO_PI;
        Unheard unheard = unheard(level, zone, ground(level, player.getBlockX() + (int) (Math.cos(angle) * 9), player.getBlockZ() + (int) (Math.sin(angle) * 9)));
        if (unheard != null) {
            unheard.setTarget(player);
            level.playSound(null, unheard.blockPosition(), ModSounds.WORD_RISE.get(), SoundSource.HOSTILE, 1.2f, 0.9f);
            player.displayClientMessage(Component.translatable("message.bellwardens.zone_loud"), true);
        }
    }

    /** Ранг росте зі щаблем прохання: перший щабель знає лише Шепіт, п'ятий кличе Глибінь. */
    private static Unheard unheard(ServerLevel level, QuietZone zone, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return null;
        }
        int top = Mth.clamp(zone.tier(), 1, UnheardRank.values().length) - 1;
        int rank = top == 0 || level.random.nextFloat() < 0.35f ? top : level.random.nextInt(top);
        List<UnheardKind> kinds = Stream.of(UnheardKind.values()).filter(kind -> kind.rank().ordinal() == rank).toList();
        Unheard unheard = ModEntities.UNHEARD.get(kinds.get(level.random.nextInt(kinds.size()))).get().create(level);
        if (unheard != null) {
            unheard.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            unheard.setPersistenceRequired();
            place(level, zone, unheard, pos);
        }
        return unheard;
    }

    private static void place(ServerLevel level, QuietZone zone, Entity entity, BlockPos pos) {
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        QuietZones.tie(entity, zone);
        level.addFreshEntity(entity);
    }

    /** Суха точка на землі поблизу бажаної. Якщо сухої немає, підійде й перша. */
    private static BlockPos spot(ServerLevel level, QuietZone zone, double angle, double share) {
        BlockPos first = null;
        for (int tries = 0; tries < 12; tries++) {
            double turned = angle + (tries + 1) / 2 * (tries % 2 == 0 ? 0.13 : -0.13);
            double away = zone.fullRadius() * share * (1 - 0.04 * tries);
            BlockPos pos = ground(level, zone.center().getX() + (int) Math.round(Math.cos(turned) * away), zone.center().getZ() + (int) Math.round(Math.sin(turned) * away));
            if (first == null) {
                first = pos;
            }
            if (level.getFluidState(pos.below()).isEmpty() && level.getFluidState(pos).isEmpty() && Math.abs(pos.getY() - zone.center().getY()) < 12) {
                return pos;
            }
        }
        return first;
    }

    public static BlockPos ground(ServerLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }
}
