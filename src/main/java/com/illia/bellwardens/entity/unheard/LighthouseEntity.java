package com.illia.bellwardens.entity.unheard;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Мандрівний маяк. Двічі обводить усе променем на висоті голови: хто присів або сховався за стіною, того він мине. */
public final class LighthouseEntity extends Unheard {
    public static final double REACH = 15;
    /** Повний оберт променя за стільки тіків. */
    private static final int TURN = 50;
    /** Нижче від цієї висоти над основою маяка променя немає. */
    private static final double LOW = 1.55;
    private final Map<UUID, Integer> struck = new HashMap<>();
    private float from;

    public LighthouseEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.LIGHTHOUSE);
    }

    @Override
    protected int windup() {
        return 26;
    }

    @Override
    protected int duration() {
        return 100;
    }

    @Override
    protected int cooldown() {
        return 110;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < REACH;
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        // Промінь починає з протилежного боку, щоб ціль устигла його побачити.
        Vec3 way = target.position().subtract(position());
        from = (float) Math.atan2(way.z, way.x) + Mth.PI;
        setGauge(from);
    }

    @Override
    protected void release(LivingEntity target) {
        struck.clear();
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        float angle = from + Mth.TWO_PI * tick / TURN;
        setGauge(angle);
        Vec3 beam = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        for (LivingEntity foe : foes(position(), REACH, 6)) {
            Vec3 way = foe.position().subtract(position()).multiply(1, 0, 1);
            double along = way.dot(beam);
            double aside = way.subtract(beam.scale(along)).length();
            boolean high = foe.getBoundingBox().maxY > getY() + LOW;
            if (along > 0 && aside < 0.7 + foe.getBbWidth() / 2 && high && tick - struck.getOrDefault(foe.getUUID(), -99) > 20 && hasLineOfSight(foe)) {
                struck.put(foe.getUUID(), tick);
                if (strike(foe, 1.2)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100), this);
                    shove(foe, position(), 0.7, 0.25);
                }
            }
        }
    }
}
