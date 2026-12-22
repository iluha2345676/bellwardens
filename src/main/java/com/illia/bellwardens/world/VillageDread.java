package com.illia.bellwardens.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Страх у селах. Люди бояться ночі, болю й смерті, а страх кличе Нечутих. Вечірній дзвін, вислухані обіцянки
 * й тихі дні його зменшують. Для кожного села зберігається окреме число від 0 до 100.
 */
public final class VillageDread extends SavedData {
    public static final float MAX = 100;
    private static final String FILE = "bellwardens_dread";
    /** Записи ближчі за цю відстань належать одному селу. */
    private static final int SIZE = 72;
    private static final float DAWN_RELIEF = 6;
    private static final float DUSK_FEAR = 9;
    private static final float RINGING = 25;
    private static final int PEOPLE = 3;

    private static final class Village {
        private final BlockPos center;
        private float dread;
        private long day;
        private long rung;

        private Village(BlockPos center, float dread, long day, long rung) {
            this.center = center;
            this.dread = dread;
            this.day = day;
            this.rung = rung;
        }
    }

    private final List<Village> villages = new ArrayList<>();

    public static VillageDread of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(VillageDread::new, VillageDread::load), FILE);
    }

    /** Чи є поруч село: щонайменше троє людей. Повертає його середину або null. */
    public static BlockPos villageAt(ServerLevel level, BlockPos pos) {
        List<Villager> people = level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(40, 20, 40), LivingEntity::isAlive);
        if (people.size() < PEOPLE) {
            return null;
        }
        Vec3 middle = people.stream().map(Villager::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / people.size());
        return BlockPos.containing(middle);
    }

    private Village find(BlockPos pos) {
        return villages.stream().filter(village -> village.center.distSqr(pos) < SIZE * SIZE)
                .min(Comparator.comparingDouble(village -> village.center.distSqr(pos))).orElse(null);
    }

    /** Страх поблизу точки або 0, якщо села там не знають. */
    public float at(BlockPos pos) {
        Village village = find(pos);
        return village == null ? 0 : village.dread;
    }

    public void change(BlockPos pos, float amount) {
        Village village = find(pos);
        if (village != null) {
            village.dread = Mth.clamp(village.dread + amount, 0, MAX);
            setDirty();
        }
    }

    /** Записує село, якщо його ще немає, і враховує ночі, що минули. */
    public float visit(BlockPos center, long day) {
        Village village = find(center);
        if (village == null) {
            village = new Village(center, 20, day, -1);
            villages.add(village);
            setDirty();
        } else if (village.day < day) {
            // Кожна ніч лякає, кожен ранок заспокоює. Без дзвона страх потроху росте.
            float passed = Math.min(5, day - village.day);
            village.dread = Mth.clamp(village.dread + passed * (DUSK_FEAR - DAWN_RELIEF), 0, MAX);
            village.day = day;
            setDirty();
        }
        return village.dread;
    }

    /** Вечірній дзвін. Допомагає раз на день. Повертає true, якщо село його почуло. */
    public boolean ring(BlockPos bell, long day) {
        Village village = find(bell);
        if (village == null || village.rung == day) {
            return false;
        }
        village.rung = day;
        village.dread = Math.max(0, village.dread - RINGING);
        setDirty();
        return true;
    }

    /** Настрій села словами: спокій, тривога, страх або жах. */
    public static Component mood(float dread) {
        return Component.translatable("dread.bellwardens." + (dread < 25 ? "calm" : dread < 50 ? "uneasy" : dread < 75 ? "afraid" : "terrified"));
    }

    private static VillageDread load(CompoundTag tag, HolderLookup.Provider registries) {
        VillageDread result = new VillageDread();
        for (Tag each : tag.getList("Villages", Tag.TAG_COMPOUND)) {
            CompoundTag village = (CompoundTag) each;
            result.villages.add(new Village(BlockPos.of(village.getLong("Center")), village.getFloat("Dread"), village.getLong("Day"), village.getLong("Rung")));
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Village village : villages) {
            CompoundTag each = new CompoundTag();
            each.putLong("Center", village.center.asLong());
            each.putFloat("Dread", village.dread);
            each.putLong("Day", village.day);
            each.putLong("Rung", village.rung);
            list.add(each);
        }
        tag.put("Villages", list);
        return tag;
    }
}
