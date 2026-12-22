package com.illia.bellwardens.entity;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Небезпеки, які істота лишає довкола себе: хвилі по землі, позначені кола й смуги. Кожну видно заздалегідь.
 * Хто саме є ворогом і наскільки сильний удар, вирішує сама істота.
 */
public final class Hazards {
    /** Істота, що керує небезпеками. */
    public interface Source {
        List<LivingEntity> foes(Vec3 center, double radius, double height);

        boolean strike(LivingEntity target, double factor);

        int hazardColor();
    }

    private record Wave(Vec3 center, float radius, float factor, int born, Set<UUID> struck) {}

    private record Mark(Vec3 center, float radius, float factor, int due, ParticleOptions burst, Consumer<LivingEntity> effect) {}

    private record Lane(Vec3 from, Vec3 way, float length, float half, float factor, int due, ParticleOptions burst) {}

    private final Mob owner;
    private final Source source;
    private final List<Wave> waves = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    private final List<Lane> lanes = new ArrayList<>();

    public <T extends Mob & Source> Hazards(T owner) {
        this.owner = owner;
        this.source = owner;
    }

    /** Звукова хвиля по землі. Її видно як коло, і її можна перестрибнути. */
    public void wave(Vec3 center, float radius, float factor) {
        waves.add(new Wave(center, radius, factor, owner.tickCount, new HashSet<>()));
        RingOptions.send((ServerLevel) owner.level(), center, source.hazardColor(), radius);
    }

    /** Коло, у яке за delay тіків щось упаде. */
    public void mark(Vec3 center, float radius, float factor, int delay, ParticleOptions burst, Consumer<LivingEntity> effect) {
        marks.add(new Mark(center, radius, factor, owner.tickCount + delay, burst, effect));
    }

    /** Пряма смуга від точки from у напрямку way. */
    public void lane(Vec3 from, Vec3 way, float length, float half, float factor, int delay, ParticleOptions burst) {
        lanes.add(new Lane(from, way.multiply(1, 0, 1).normalize(), length, half, factor, owner.tickCount + delay, burst));
    }

    public void clear() {
        waves.clear();
        marks.clear();
        lanes.clear();
    }

    public void tick() {
        ServerLevel level = (ServerLevel) owner.level();
        waves.removeIf(this::tickWave);
        marks.removeIf(mark -> tickMark(level, mark));
        lanes.removeIf(lane -> tickLane(level, lane));
    }

    private boolean tickWave(Wave wave) {
        // Та сама крива, за якою росте коло на екрані.
        float life = 10 + Mth.ceil(wave.radius);
        float progress = (owner.tickCount - wave.born) / life;
        float reach = wave.radius * Mth.sin(Math.min(1, progress) * Mth.HALF_PI);
        for (LivingEntity target : source.foes(wave.center, reach + 0.5, 2)) {
            double distance = target.position().subtract(wave.center).horizontalDistance();
            if (target.onGround() && Math.abs(distance - reach) < 0.9 && wave.struck.add(target.getUUID()) && source.strike(target, wave.factor)) {
                shove(target, wave.center, 0.55, 0.3);
            }
        }
        return progress >= 1;
    }

    private boolean tickMark(ServerLevel level, Mark mark) {
        int left = mark.due - owner.tickCount;
        if (left > 0) {
            if (left % 6 == 0) {
                RingOptions.send(level, mark.center, source.hazardColor(), mark.radius);
            }
            return false;
        }
        level.sendParticles(mark.burst, mark.center.x, mark.center.y + 0.3, mark.center.z, 14, mark.radius * 0.45, 0.2, mark.radius * 0.45, 0.08);
        for (LivingEntity target : source.foes(mark.center, mark.radius, 2.5)) {
            if (source.strike(target, mark.factor) && mark.effect != null) {
                mark.effect.accept(target);
            }
        }
        return true;
    }

    private boolean tickLane(ServerLevel level, Lane lane) {
        int left = lane.due - owner.tickCount;
        Vec3 side = new Vec3(-lane.way.z, 0, lane.way.x).scale(lane.half);
        if (left > 0) {
            if (left % 4 == 0) {
                DustParticleOptions dust = new DustParticleOptions(Vec3.fromRGB24(source.hazardColor()).toVector3f(), 1.4f);
                for (float along = 0; along <= lane.length; along += 1) {
                    Vec3 at = lane.from.add(lane.way.scale(along));
                    for (int edge = -1; edge <= 1; edge += 2) {
                        level.sendParticles(dust, at.x + side.x * edge, at.y + 0.15, at.z + side.z * edge, 1, 0, 0, 0, 0);
                    }
                }
            }
            return false;
        }
        for (float along = 0; along <= lane.length; along += 1) {
            Vec3 at = lane.from.add(lane.way.scale(along));
            level.sendParticles(lane.burst, at.x, at.y + 0.4, at.z, 3, lane.half * 0.5, 0.3, lane.half * 0.5, 0.05);
        }
        for (LivingEntity target : source.foes(lane.from, lane.length + 1, 3)) {
            Vec3 way = target.position().subtract(lane.from).multiply(1, 0, 1);
            double along = way.dot(lane.way);
            double aside = way.subtract(lane.way.scale(along)).length();
            if (along > -1 && along < lane.length && aside < lane.half + target.getBbWidth() / 2 && source.strike(target, lane.factor)) {
                Targets.push(target, lane.way.scale(0.9).add(0, 0.4, 0));
            }
        }
        return true;
    }

    /** Відштовхує ціль від точки. */
    public static void shove(LivingEntity target, Vec3 from, double strength, double lift) {
        Vec3 way = target.position().subtract(from).multiply(1, 0, 1).normalize();
        Targets.push(target, way.scale(strength).add(0, lift, 0));
    }
}
