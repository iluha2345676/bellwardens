package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Крісло-гойдалка. Тричі хитнеться й кидається вперед, а врізавшись у стіну, довго не може встати. */
public final class RockingChairEntity extends DashingUnheard {
    private boolean stuck;

    public RockingChairEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.ROCKING_CHAIR);
    }

    @Override
    protected int windup() {
        return 30;
    }

    @Override
    protected int duration() {
        return 14;
    }

    @Override
    protected int cooldown() {
        return 70;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return onGround() && distanceTo(target) < 9 && hasLineOfSight(target);
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        if (tick % 10 == 0) {
            playSound(SoundEvents.WOOD_STEP, 1, 0.7f);
        }
        if (tick < windup() - 6) {
            aim(target);
        }
    }

    @Override
    protected void release(LivingEntity target) {
        stuck = false;
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        if (!stuck && dash(0.75, 1.3, 0.35)) {
            stuck = true;
            playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.8f, 0.9f);
            addEffect(new MobEffectInstance(ModEffects.STAGGER, 60, 0, false, true, true));
        }
    }
}
