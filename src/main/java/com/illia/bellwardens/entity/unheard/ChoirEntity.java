package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Порожній хор: чотири строї без співаків. Чотири голоси вступають по черзі хвилями, а п'ятий накриває всіх, хто стоїть далеко. */
public final class ChoirEntity extends Unheard {
    private static final int BEAT = 22;
    public static final double CLOSE = 4;

    public ChoirEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.CHOIR);
    }

    @Override
    protected int windup() {
        return 24;
    }

    @Override
    protected int duration() {
        return 6 * BEAT + 6;
    }

    @Override
    protected int cooldown() {
        return getHealth() < getMaxHealth() / 2 ? 60 : 110;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 18;
    }

    @Override
    protected void release(LivingEntity target) {
        sing(0);
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        if (tick % BEAT == 0 && tick / BEAT < 4) {
            sing(tick / BEAT);
        }
        if (tick > 4 * BEAT && tick < 6 * BEAT && tick % 4 == 0) {
            // Останній голос: безпечно лише всередині світлого кола.
            setGauge(1);
            RingOptions.send((ServerLevel) level(), position(), RingOptions.AMBER, (float) CLOSE);
        }
        if (tick == 6 * BEAT) {
            setGauge(0);
            playSound(ModSounds.UNHEARD_ACTS.get(kind()).get(), 2, 0.6f);
            RingOptions.send((ServerLevel) level(), position(), kind().rank().color(), 20);
            for (LivingEntity foe : foes(position(), 20, 8)) {
                if (foe.position().subtract(position()).horizontalDistance() > CLOSE + 0.5 && strike(foe, 1.6)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
                }
            }
        }
    }

    private void sing(int voice) {
        wave(position(), 11, 0.8f);
        playSound(ModSounds.UNHEARD_ACTS.get(kind()).get(), 1.4f, new float[] {0.8f, 0.9f, 1, 1.2f}[voice]);
    }

    @Override
    protected void end() {
        setGauge(0);
    }
}
