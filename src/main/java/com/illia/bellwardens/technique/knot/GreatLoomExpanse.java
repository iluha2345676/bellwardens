package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Ткацький стан». Підлога виткана зі смуг двох кольорів. Перед ударом нитки одного кольору здіймаються, і бердо
 * проходить під ними: безпечно лише тому, хто стоїть на піднятій смузі. Решту притискає й обплутує.
 */
public final class GreatLoomExpanse extends ExpanseType {
    private static final float OWNER_REWARD = 15;

    public GreatLoomExpanse() {
        super(Attunement.KNOT);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new LoomTerrain().build(level, center);
    }

    @Override
    public int ticksToStrike(int age) {
        return LoomRhythm.ticksToBeat(age);
    }

    @Override
    public void tick(Expanse expanse) {
        int phase = LoomRhythm.phase(expanse.age());
        if (phase == LoomRhythm.LIFT) {
            expanse.play(ModSounds.LOOM_LIFT.get(), 1);
        } else if (phase == 0 && expanse.age() > 0) {
            beat(expanse, LoomRhythm.lifted(expanse.age() - 1));
        }
    }

    private static void beat(Expanse expanse, int lifted) {
        expanse.play(ModSounds.LOOM_BEAT.get(), 1);
        for (LivingEntity target : expanse.enemies()) {
            if (!isLifted(expanse, target.position(), lifted) && expanse.strike(target)) {
                Tangle.add(target, 2);
            }
        }
        // Господареві верстат повертає відгін, якщо той теж тримається правильної смуги.
        ServerPlayer owner = expanse.owner();
        if (isLifted(expanse, owner.position(), lifted)) {
            WardenData data = WardenData.get(owner);
            data.setEnergy(data.energy() + OWNER_REWARD);
        }
    }

    private static boolean isLifted(Expanse expanse, Vec3 position, int lifted) {
        return LoomRhythm.strip(position.z - expanse.centerVec().z) == lifted;
    }
}
