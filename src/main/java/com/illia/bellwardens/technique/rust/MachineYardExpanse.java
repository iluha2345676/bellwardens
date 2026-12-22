package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Цвинтар машин». Старі преси, крани й конвеєри ще працюють за розкладом. Табло завчасно показує наступну машину,
 * і від кожної ховаються інакше. Господареві після кожного удару дістається уламок.
 */
public final class MachineYardExpanse extends ExpanseType {
    private static final double DRAG = 0.05;

    public MachineYardExpanse() {
        super(Attunement.RUST);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new YardTerrain().build(level, center);
    }

    @Override
    public int ticksToStrike(int age) {
        return YardRhythm.ticksToStrike(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int phase = YardRhythm.phase(expanse.age());
        int next = expanse.age() / YardRhythm.PERIOD;
        if (phase == YardRhythm.WARN) {
            expanse.play(ModSounds.YARD_WARN.get(), 1);
        } else if (phase == 0 && next > 0) {
            work(expanse, next - 1);
        }
        if (phase > YardRhythm.WARN && YardRhythm.machine(next) == YardRhythm.Machine.SHREDDER) {
            drag(expanse, YardRhythm.direction(next));
        }
    }

    /** Стрічка під ногами тягне до подрібнювача, але від неї можна втекти. */
    private static void drag(Expanse expanse, int direction) {
        for (LivingEntity target : expanse.enemies()) {
            if (target.onGround()) {
                Targets.push(target, target.getDeltaMovement().add(direction * DRAG, 0, 0));
            }
        }
    }

    private static void work(Expanse expanse, int beat) {
        expanse.play(ModSounds.YARD_STRIKE.get(), 1);
        Vec3 center = expanse.centerVec();
        for (LivingEntity target : expanse.enemies()) {
            if (YardRhythm.isStruck(beat, target.getX() - center.x, target.getZ() - center.z)) {
                expanse.strike(target);
            }
        }
        Scrap.add(expanse.owner());
    }
}
