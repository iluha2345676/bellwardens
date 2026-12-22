package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Дно без моря». Сухе дно, над яким досі висять кораблі. Кожні вісім секунд море на мить повертається:
 * підіймає ворогів, а тоді зникає з ударом дзвона. Хто тримається якірного ланцюга, того вода не зрушить.
 */
public final class SeabedExpanse extends ExpanseType {
    private static final int LIFT_REFRESH = 4;
    private static final double CHAIN_REACH = 2;

    public SeabedExpanse() {
        super(Attunement.TIDE);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new SeabedTerrain().build(level, center);
    }

    @Override
    public int ticksToStrike(int age) {
        return SeaMemory.ticksToEbb(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int age = expanse.age();
        int phase = SeaMemory.phase(age);
        if (phase == SeaMemory.WARNING) {
            expanse.play(ModSounds.SEABED_SURGE.get(), 1);
        }
        if (SeaMemory.isFlooded(age)) {
            if (phase % LIFT_REFRESH == 0) {
                expanse.enemies().forEach(target -> lift(expanse, target));
                expanse.owner().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, true, false, true));
            }
        } else if (phase == 0 && age > 0) {
            ebb(expanse);
        }
    }

    private static void lift(Expanse expanse, LivingEntity target) {
        if (SmallCircleEntity.isSheltered(target) || holdsChain(expanse, target)) {
            target.removeEffect(MobEffects.LEVITATION);
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT_REFRESH + 2, 3, true, false, false), expanse.owner());
        }
    }

    /** Море зникає разом: удар дістає всіх, а підняті ще й падають. */
    private static void ebb(Expanse expanse) {
        expanse.play(ModSounds.EXPANSE_TOLL.get(), 1);
        RingOptions.send(expanse.level(), expanse.centerVec().add(0, 1, 0), RingOptions.AMBER, ExpanseDimension.RADIUS);
        for (LivingEntity target : expanse.enemies()) {
            target.removeEffect(MobEffects.LEVITATION);
            expanse.strike(target);
        }
    }

    private static boolean holdsChain(Expanse expanse, LivingEntity target) {
        Vec3 position = target.position().subtract(expanse.centerVec());
        for (BlockPos chain : SeabedTerrain.CHAINS) {
            double dx = position.x - chain.getX();
            double dz = position.z - chain.getZ();
            if (dx * dx + dz * dz < CHAIN_REACH * CHAIN_REACH) {
                return true;
            }
        }
        return false;
    }
}
