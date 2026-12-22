package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Довга ніч». Замерзле озеро, п'ять ліхтарів і темрява, що насувається хвилями. Гості мусять щоразу шукати
 * ліхтар, який не згасне. На господаря ніч працює сама: під кожним, кого вона вкусила, росте паморозь.
 */
public final class LongNightExpanse extends ExpanseType {
    public LongNightExpanse() {
        super(Attunement.RIME);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new LakeTerrain().build(level, center);
    }

    @Override
    public int ticksToStrike(int age) {
        return LanternRhythm.ticksToStrike(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int phase = LanternRhythm.phase(expanse.age());
        if (phase == LanternRhythm.WARN) {
            expanse.play(ModSounds.NIGHT_WARN.get(), 1);
        } else if (phase == 0 && expanse.age() > 0) {
            fall(expanse, expanse.age() / LanternRhythm.PERIOD - 1);
        }
    }

    private static void fall(Expanse expanse, int beat) {
        expanse.play(ModSounds.NIGHT_FALL.get(), 1);
        Vec3 center = expanse.centerVec();
        for (LivingEntity target : expanse.enemies()) {
            if (!LanternRhythm.isWarm(beat, target.getX() - center.x, target.getZ() - center.z) && expanse.strike(target)) {
                Frost.chill(expanse.owner(), target);
                Frost.draw(expanse.owner(), target.position(), target.getYRot());
            }
        }
    }
}
