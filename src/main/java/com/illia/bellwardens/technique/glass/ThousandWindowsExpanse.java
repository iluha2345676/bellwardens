package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.expanse.LightRayEntity;
import com.illia.bellwardens.entity.expanse.WindowEntity;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Тисяча вікон». Темна зала, де навколо стоять вікна. Один промінь стрибає від вікна до вікна: спершу видно його
 * шлях, а тоді він спалахує й б'є кожного, хто заступив йому світло. Розбите вікно обриває промінь.
 */
public final class ThousandWindowsExpanse extends ExpanseType {
    private static final int OUTER = 12;
    private static final double OUTER_RADIUS = 20.5;
    private static final int INNER = 4;
    private static final double INNER_RADIUS = 9;
    private static final int HOPS = 4;
    private static final double MIN_HOP = 9;
    private static final double HALF_WIDTH = 1.1;
    private static final float OWNER_REWARD = 15;

    public ThousandWindowsExpanse() {
        super(Attunement.GLASS);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new WindowHallTerrain().build(level, center);
    }

    @Override
    public void begin(Expanse expanse) {
        for (int i = 0; i < OUTER; i++) {
            place(expanse, Mth.TWO_PI * (i + 0.5f) / OUTER, OUTER_RADIUS);
        }
        for (int i = 0; i < INNER; i++) {
            place(expanse, Mth.TWO_PI * (i + 0.5f) / INNER, INNER_RADIUS);
        }
    }

    private static void place(Expanse expanse, float angle, double radius) {
        Vec3 spot = expanse.centerVec().add(Mth.cos(angle) * radius, 1, Mth.sin(angle) * radius);
        expanse.level().addFreshEntity(WindowEntity.create(expanse.owner(), spot, angle * Mth.RAD_TO_DEG + 90));
    }

    @Override
    public int ticksToStrike(int age) {
        return WindowRhythm.ticksToFlash(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int phase = WindowRhythm.phase(expanse.age());
        if (phase == WindowRhythm.AIM) {
            aim(expanse);
        } else if (phase == 0 && expanse.age() > 0) {
            flash(expanse);
        }
    }

    // --- Шлях променя ---

    private static void aim(Expanse expanse) {
        List<WindowEntity> windows = expanse.level().getEntitiesOfClass(WindowEntity.class,
                ExpanseDimension.bounds(expanse.center()), window -> !window.isBroken());
        List<LivingEntity> foes = expanse.enemies();
        if (windows.size() < 2 || foes.isEmpty()) {
            return;
        }
        RandomSource random = expanse.level().random;
        List<WindowEntity> path = firstHop(windows, foes.get(random.nextInt(foes.size())).position());
        while (path.size() > 1 && path.size() <= HOPS) {
            WindowEntity last = path.getLast();
            Vec3 bait = foes.get(random.nextInt(foes.size())).position();
            WindowEntity next = windows.stream().filter(window -> !path.contains(window) && window.distanceTo(last) >= MIN_HOP)
                    .min(Comparator.comparingDouble(window -> LightRayEntity.distance(bait, last.position(), window.position())
                            + random.nextDouble() * 5)).orElse(null);
            if (next == null) {
                break;
            }
            path.add(next);
        }
        if (path.size() > 1) {
            expanse.level().addFreshEntity(LightRayEntity.create(expanse.owner(), expanse.centerVec(), path));
            expanse.play(ModSounds.WINDOW_AIM.get(), 1);
        }
    }

    /** Перший відрізок проходить якнайближче до вибраного ворога. */
    private static List<WindowEntity> firstHop(List<WindowEntity> windows, Vec3 bait) {
        List<WindowEntity> best = new ArrayList<>();
        double bestDistance = Double.MAX_VALUE;
        for (WindowEntity from : windows) {
            for (WindowEntity to : windows) {
                double distance = LightRayEntity.distance(bait, from.position(), to.position());
                if (from != to && from.distanceTo(to) >= MIN_HOP && distance < bestDistance) {
                    bestDistance = distance;
                    best = new ArrayList<>(List.of(from, to));
                }
            }
        }
        return best;
    }

    private static void flash(Expanse expanse) {
        for (LightRayEntity ray : expanse.level().getEntitiesOfClass(LightRayEntity.class, ExpanseDimension.bounds(expanse.center()))) {
            if (!ray.flash()) {
                continue;
            }
            expanse.play(ModSounds.WINDOW_FLASH.get(), 1);
            for (LivingEntity target : expanse.enemies()) {
                if (ray.touches(target.position(), HALF_WIDTH + target.getBbWidth() / 2) && expanse.strike(target)) {
                    Shards.add(target, 2);
                }
            }
            // Господаря світло не ранить, а повертає йому відгін.
            ServerPlayer owner = expanse.owner();
            if (ray.touches(owner.position(), HALF_WIDTH)) {
                WardenData data = WardenData.get(owner);
                data.setEnergy(Math.min(data.maxEnergy(), data.energy() + OWNER_REWARD));
            }
        }
    }
}
