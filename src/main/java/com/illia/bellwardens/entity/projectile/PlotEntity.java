package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Ділянка землеміра: одна, дві або три крейдяні позначки. Третя замикає межу. Що менша ділянка, то дошкульніша межа. */
public final class PlotEntity extends AbilityEntity {
    public static final int LIFE = 180;
    private static final int WAIT = 240;
    private static final double FARTHEST = 16;
    private static final EntityDataAccessor<Vector3f> SECOND = SynchedEntityData.defineId(PlotEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> THIRD = SynchedEntityData.defineId(PlotEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> MARKS = SynchedEntityData.defineId(PlotEntity.class, EntityDataSerializers.INT);

    private final Set<UUID> inside = new HashSet<>();
    private int age;

    public PlotEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static PlotEntity create(ServerPlayer player, Vec3 spot, float power) {
        PlotEntity plot = new PlotEntity(ModEntities.PLOT.get(), player.level());
        plot.setOwner(player);
        plot.damage = power;
        plot.moveTo(spot.x, spot.y, spot.z, 0, 0);
        plot.sound(ModSounds.CHALK_MARK.get(), 1);
        return plot;
    }

    /** Розпочата ділянка цього гравця або null. */
    public static PlotEntity unfinished(ServerPlayer player) {
        return player.level().getEntitiesOfClass(PlotEntity.class, player.getBoundingBox().inflate(40),
                plot -> plot.isOwnedBy(player) && !plot.isClosed()).stream().findFirst().orElse(null);
    }

    public static boolean holds(ServerPlayer player, LivingEntity target) {
        return !target.level().getEntitiesOfClass(PlotEntity.class, target.getBoundingBox().inflate(FARTHEST),
                plot -> plot.isOwnedBy(player) && plot.isClosed() && plot.contains(target.position())).isEmpty();
    }

    public int marks() {
        return entityData.get(MARKS);
    }

    public boolean isClosed() {
        return marks() == 3;
    }

    /** Позначка за номером від 0, відносно першої. */
    public Vec3 corner(int index) {
        return index == 0 ? Vec3.ZERO : new Vec3(entityData.get(index == 1 ? SECOND : THIRD));
    }

    /** Ставить наступну позначку. Надто далека стає початком нової ділянки. */
    public void mark(Vec3 spot) {
        Vec3 offset = spot.subtract(position());
        if (offset.length() > FARTHEST) {
            setPos(spot);
            entityData.set(MARKS, 1);
        } else {
            entityData.set(marks() == 1 ? SECOND : THIRD, offset.toVector3f());
            entityData.set(MARKS, marks() + 1);
        }
        age = 0;
        sound(isClosed() ? ModSounds.CHALK_CLOSE.get() : ModSounds.CHALK_MARK.get(), 0.9f + 0.15f * marks());
    }

    public double area() {
        Vec3 a = corner(1);
        Vec3 b = corner(2);
        return Math.abs(a.x * b.z - a.z * b.x) / 2;
    }

    /** Чи стоїть точка всередині трикутника. */
    public boolean contains(Vec3 point) {
        Vec3 p = point.subtract(position());
        boolean positive = false;
        boolean negative = false;
        for (int i = 0; i < 3; i++) {
            Vec3 a = corner(i);
            Vec3 b = corner((i + 1) % 3);
            double side = (p.x - b.x) * (a.z - b.z) - (a.x - b.x) * (p.z - b.z);
            positive |= side > 0;
            negative |= side < 0;
        }
        return !(positive && negative) && Math.abs(p.y) < 5;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (++age > (isClosed() ? LIFE : WAIT)) {
            discard();
            return;
        }
        if (!isClosed()) {
            return;
        }
        Vec3 center = position().add(corner(1).add(corner(2)).scale(1 / 3.0));
        for (LivingEntity target : Targets.foesAround(owner, center, FARTHEST, 5)) {
            boolean within = contains(target.position());
            if (within) {
                inside.add(target.getUUID());
            } else if (inside.remove(target.getUUID())) {
                // Межа перетнута: ворога відкидає назад на ділянку.
                float bite = damage * (float) Mth.clamp(60 / Math.max(1, area()), 3, 12);
                target.invulnerableTime = 0;
                Targets.hurt(owner, Targets.PEAL, this, target, bite);
                Vec3 back = center.subtract(target.position()).multiply(1, 0, 1).normalize();
                Targets.push(target, back.scale(0.75).add(0, 0.25, 0));
                RingOptions.send(owner.serverLevel(), target.position(), 0xF4F0E4, 1.6f);
                sound(ModSounds.CHALK_CLOSE.get(), 1.4f);
            }
        }
    }

    private void sound(SoundEvent sound, float pitch) {
        level().playSound(null, blockPosition(), sound, SoundSource.PLAYERS, 1, pitch);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SECOND, new Vector3f());
        builder.define(THIRD, new Vector3f());
        builder.define(MARKS, 1);
    }
}
