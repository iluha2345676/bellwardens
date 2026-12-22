package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.construct.MakitraEntity;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Гончарня велетнів». Усі стоять на крузі завбільшки з площу. Він крутиться, несе гостей і обмазує їх глиною,
 * а тоді величезна піч дихає жаром. Посередині круга спокійно, а до того, хто в стрибку, глина не липне.
 */
public final class GiantWorkshopExpanse extends ExpanseType {
    private static final int PUSH_INTERVAL = 4;
    private static final int SMEAR_INTERVAL = 25;
    private static final int EMBER = 0xF08A3C;

    public GiantWorkshopExpanse() {
        super(Attunement.CLAY);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new WorkshopTerrain().build(level, center);
    }

    @Override
    public int ticksToStrike(int age) {
        return WheelRhythm.ticksToBreath(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int age = expanse.age();
        int phase = WheelRhythm.phase(age);
        if (phase == WheelRhythm.SPIN) {
            expanse.play(ModSounds.WORKSHOP_SPIN.get(), 1);
        } else if (phase == WheelRhythm.HEAT) {
            expanse.play(ModSounds.WORKSHOP_HEAT.get(), 1);
        }
        if (WheelRhythm.isSpinning(age)) {
            for (LivingEntity target : expanse.enemies()) {
                spin(expanse, target, phase - WheelRhythm.SPIN);
            }
        } else if (phase == 0 && age > 0) {
            breathe(expanse);
        }
    }

    private static void spin(Expanse expanse, LivingEntity target, int since) {
        Vec3 out = target.position().subtract(expanse.centerVec()).multiply(1, 0, 1);
        double distance = out.length();
        if (!target.onGround() || distance < WheelRhythm.CALM || SmallCircleEntity.isSheltered(target)) {
            return;
        }
        if (since % PUSH_INTERVAL == 0) {
            Vec3 away = out.scale(1 / distance);
            double strength = (0.16 + 0.012 * distance) * WheelRhythm.speed(expanse.age());
            Targets.push(target, target.getDeltaMovement().multiply(0.5, 1, 0.5)
                    .add(new Vec3(-away.z, 0, away.x).scale(strength)).add(away.scale(0.04)));
        }
        if (since % SMEAR_INTERVAL == SMEAR_INTERVAL - 1) {
            ClayWork.smear(target, 1);
        }
    }

    /** Подих печі: удар по всіх, сира глина на них застигає, а вироби господаря гартуються. */
    private static void breathe(Expanse expanse) {
        expanse.play(ModSounds.EXPANSE_TOLL.get(), 0.75f);
        RingOptions.send(expanse.level(), expanse.centerVec().add(0, 1.1, 0), EMBER, ExpanseDimension.RADIUS);
        for (LivingEntity target : expanse.enemies()) {
            if (expanse.strike(target)) {
                ClayWork.bake(expanse.owner(), target);
            }
        }
        for (MakitraEntity makitra : expanse.level().getEntitiesOfClass(MakitraEntity.class, ExpanseDimension.bounds(expanse.center()))) {
            if (makitra.isOwnedBy(expanse.owner())) {
                makitra.fire();
            }
        }
        ClayCoatAbility.harden(expanse.owner());
    }
}
