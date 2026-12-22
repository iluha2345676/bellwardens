package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Гармошка. Стискається й перелітає до цілі, а від удару об землю розходиться звук: його треба перестрибнути. */
public final class AccordionEntity extends Unheard {
    private boolean landed;

    public AccordionEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.ACCORDION);
    }

    @Override
    protected int windup() {
        return 18;
    }

    @Override
    protected int duration() {
        return 44;
    }

    @Override
    protected int cooldown() {
        return 60;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return onGround() && distanceTo(target) < 13;
    }

    @Override
    protected void release(LivingEntity target) {
        landed = false;
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        setDeltaMovement(way.x * 0.085, 0.75, way.z * 0.085);
        hasImpulse = true;
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        if (landed || tick < 5 || !onGround()) {
            return;
        }
        landed = true;
        for (LivingEntity foe : foes(position(), 2, 1.5)) {
            strike(foe, 1.2);
        }
        wave(position(), 8, 0.9f);
        playSound(ModSounds.UNHEARD_ACTS.get(kind()).get(), 1.4f, 0.7f);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // Міхи пружні: падіння їм не шкодить.
    }
}
