package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Вітряк на двох ногах. Спершу втягує повітря до крил, які ранять, а тоді видуває все геть. */
public final class WindmillEntity extends Unheard {
    private static final int PULL = 40;

    public WindmillEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.WINDMILL);
    }

    @Override
    protected int windup() {
        return 20;
    }

    @Override
    protected int duration() {
        return 66;
    }

    @Override
    protected int cooldown() {
        return 100;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 10;
    }

    @Override
    protected void release(LivingEntity target) {}

    @Override
    protected void act(LivingEntity target, int tick) {
        boolean pull = tick <= PULL;
        setGauge(pull ? 1 : -1);
        for (LivingEntity foe : foes(position(), 10, 4)) {
            if (foe instanceof Player player && player.isShiftKeyDown() && player.onGround()) {
                // Хто присів і тримається землі, того вітер майже не бере.
                continue;
            }
            Vec3 way = position().subtract(foe.position()).multiply(1, 0, 1);
            double distance = Math.max(1, way.length());
            Targets.push(foe, foe.getDeltaMovement().multiply(0.75, 1, 0.75).add(way.normalize().scale(pull ? 0.11 : -0.2 / Math.sqrt(distance))));
        }
        if (pull && tick % 10 == 0) {
            for (LivingEntity foe : foes(position(), 2.6, 3)) {
                strike(foe, 0.8);
            }
        }
        for (int i = 0; i < 3; i++) {
            Vec3 at = position().add(random.nextGaussian() * 4, 0.6 + random.nextDouble() * 2, random.nextGaussian() * 4);
            Vec3 way = position().add(0, 1.5, 0).subtract(at).scale(pull ? 0.07 : -0.09);
            ((ServerLevel) level()).sendParticles(ModParticles.POLLEN.get(), at.x, at.y, at.z, 0, way.x, way.y, way.z, 1);
        }
    }

    @Override
    protected void end() {
        setGauge(0);
    }
}
