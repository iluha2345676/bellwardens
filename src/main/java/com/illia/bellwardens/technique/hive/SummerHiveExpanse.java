package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Вулик літа». Рій перелітає велетенськими сотами. Чарунки, куди він прямує, дзижчать і світяться, тому гості
 * мусять щоразу переходити туди, звідки він щойно вилетів. Господареві повертаються бджоли.
 */
public final class SummerHiveExpanse extends ExpanseType {
    public SummerHiveExpanse() {
        super(Attunement.HIVE);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new CombTerrain().build(level, center);
    }

    @Override
    public int ticksToStrike(int age) {
        return CombRhythm.ticksToStrike(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int phase = CombRhythm.phase(expanse.age());
        if (phase == CombRhythm.WARN) {
            expanse.play(ModSounds.COMB_WARN.get(), 1);
        } else if (phase == 0 && expanse.age() > 0) {
            settle(expanse, expanse.age() / CombRhythm.PERIOD - 1);
        }
    }

    private static void settle(Expanse expanse, int beat) {
        expanse.play(ModSounds.COMB_SWARM.get(), 1);
        Vec3 center = expanse.centerVec();
        for (LivingEntity target : expanse.enemies()) {
            if (CombRhythm.isSwarmed(beat, CombRhythm.cell(target.getX() - center.x, target.getZ() - center.z))) {
                expanse.strike(target);
            }
        }
        Swarm.welcome(expanse.owner());
    }
}
