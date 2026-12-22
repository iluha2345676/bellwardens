package com.illia.bellwardens.entity.expanse;

import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.expanse.ExpanseFixture;
import com.illia.bellwardens.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Промінь між вікнами: ламана, яку спершу лише видно, а потім заливає світло. Час задає ThousandWindowsExpanse. */
public final class LightRayEntity extends AbilityEntity implements ExpanseFixture {
    public static final int FADE_TICKS = 12;
    private static final EntityDataAccessor<CompoundTag> PATH =
            SynchedEntityData.defineId(LightRayEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> FLASHED =
            SynchedEntityData.defineId(LightRayEntity.class, EntityDataSerializers.BOOLEAN);
    private static final String POINTS = "Points";

    /** Вікна вздовж шляху. Існує лише на сервері. */
    private List<WindowEntity> windows = List.of();
    private List<Vec3> points = List.of();
    private int flashedAt;

    public LightRayEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static LightRayEntity create(ServerPlayer owner, Vec3 center, List<WindowEntity> path) {
        LightRayEntity ray = new LightRayEntity(ModEntities.LIGHT_RAY.get(), owner.level());
        ray.setOwner(owner);
        ray.setPos(center.x, center.y + 1, center.z);
        ray.setPath(path);
        return ray;
    }

    private void setPath(List<WindowEntity> path) {
        windows = List.copyOf(path);
        ListTag numbers = new ListTag();
        for (WindowEntity window : path) {
            Vec3 offset = window.position().subtract(position());
            numbers.add(FloatTag.valueOf((float) offset.x));
            numbers.add(FloatTag.valueOf((float) offset.z));
        }
        CompoundTag tag = new CompoundTag();
        tag.put(POINTS, numbers);
        entityData.set(PATH, tag);
    }

    /** Точки ламаної відносно самої сутності. */
    public List<Vec3> points() {
        return points;
    }

    public boolean hasFlashed() {
        return entityData.get(FLASHED);
    }

    public float sinceFlash(float partialTick) {
        return tickCount - flashedAt + partialTick;
    }

    /** Спалах. Повертає false, якщо він уже був. */
    public boolean flash() {
        if (hasFlashed()) {
            return false;
        }
        entityData.set(FLASHED, true);
        return true;
    }

    /** Чи стоїть точка на шляху світла. Висота не важить: світло падає завісою. */
    public boolean touches(Vec3 position, double halfWidth) {
        Vec3 local = position.subtract(position());
        for (int i = 0; i + 1 < points.size(); i++) {
            if (distance(local, points.get(i), points.get(i + 1)) <= halfWidth) {
                return true;
            }
        }
        return false;
    }

    /** Горизонтальна відстань від точки до відрізка. */
    public static double distance(Vec3 point, Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double length = dx * dx + dz * dz;
        double t = length == 0 ? 0 : Mth.clamp(((point.x - from.x) * dx + (point.z - from.z) * dz) / length, 0, 1);
        return Math.hypot(point.x - from.x - dx * t, point.z - from.z - dz * t);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (hasFlashed()) {
            if (sinceFlash(0) > FADE_TICKS) {
                discard();
            }
            return;
        }
        for (int i = 0; i < windows.size(); i++) {
            if (windows.get(i).isBroken() || windows.get(i).isRemoved()) {
                // Світло дійшло до розбитого вікна й далі не йде.
                setPath(new ArrayList<>(windows.subList(0, i)));
                break;
            }
        }
        if (windows.size() < 2) {
            discard();
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == PATH) {
            ListTag numbers = entityData.get(PATH).getList(POINTS, Tag.TAG_FLOAT);
            List<Vec3> read = new ArrayList<>();
            for (int i = 0; i + 1 < numbers.size(); i += 2) {
                read.add(new Vec3(numbers.getFloat(i), 0, numbers.getFloat(i + 1)));
            }
            points = read;
        } else if (key == FLASHED) {
            flashedAt = tickCount;
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(26, 6, 26);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PATH, new CompoundTag());
        builder.define(FLASHED, false);
    }
}
