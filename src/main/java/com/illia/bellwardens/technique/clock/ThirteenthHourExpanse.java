package com.illia.bellwardens.technique.clock;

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
 * «Тринадцята година». Гості стоять на велетенському циферблаті. Коли б'є годинник, дві стрілки рушають з однієї
 * години в різні боки. Довга мете зовнішнє коло, коротка середину, тож безпечний клин завжди є, але всередині
 * й зовні він різний.
 */
public final class ThirteenthHourExpanse extends ExpanseType {
    public ThirteenthHourExpanse() {
        super(Attunement.CLOCK);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new DialTerrain().build(level, center);
    }

    @Override
    public int ticksToStrike(int age) {
        return DialRhythm.ticksToStrike(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int phase = DialRhythm.phase(expanse.age());
        if (phase == DialRhythm.WARN) {
            expanse.play(ModSounds.DIAL_WIND.get(), 1);
        }
        int beat = expanse.age() / DialRhythm.PERIOD - 1;
        if (beat < 0) {
            return;
        }
        if (phase == 0) {
            expanse.play(ModSounds.DIAL_STRIKE.get(), 1);
            Spring.wind(expanse.owner());
        }
        if (phase < DialRhythm.SWEEP) {
            sweep(expanse, beat, DialRhythm.swept(phase), DialRhythm.swept(phase + 1));
        }
    }

    /** Б'є тих, кого стрілки минули за цей тік. */
    private static void sweep(Expanse expanse, int beat, float from, float to) {
        Vec3 center = expanse.centerVec();
        for (LivingEntity target : expanse.enemies()) {
            double x = target.getX() - center.x;
            double z = target.getZ() - center.z;
            boolean inner = DialRhythm.isInner(x, z);
            int path = DialRhythm.path(beat, inner);
            double at = DialRhythm.distance(beat, x, z);
            boolean first = from == 0;
            if ((first ? at >= 0 : at > from * path) && at <= to * path && expanse.strike(target)) {
                // Стрілка тягне за собою: довга за годинником, коротка проти.
                Vec3 along = new Vec3(-z, 0, x).normalize().scale(inner ? -0.8 : 0.8);
                Targets.push(target, along.add(0, 0.3, 0));
            }
        }
    }
}
