package com.illia.bellwardens.entity.unheard;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Сірник, якому сказали «я на хвилинку». Підбігає, спалахує й на якийсь час вигорає. Мокрий не горить. */
public final class MatchEntity extends Unheard {
    private static final int BURNT = 100;
    private int burnt;

    public MatchEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.MATCH);
    }

    @Override
    protected int windup() {
        return 16;
    }

    @Override
    protected int duration() {
        return 6;
    }

    @Override
    protected int cooldown() {
        return 60;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return burnt <= 0 && !isInWaterRainOrBubble() && distanceTo(target) < 2.4;
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        particles(ParticleTypes.SMALL_FLAME, position().add(0, 1, 0), 1, 0.08, 0.01);
    }

    @Override
    protected void release(LivingEntity target) {
        particles(ParticleTypes.FLAME, position().add(0, 0.8, 0), 24, 0.3, 0.12);
        for (LivingEntity foe : foes(position(), 2.6, 1.5)) {
            if (strike(foe, 1.5)) {
                foe.igniteForSeconds(3);
            }
        }
        burnt = BURNT;
        setGauge(1);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (burnt > 0 && --burnt == 0) {
            setGauge(0);
        }
    }

    /** Вигорілий сірник лише тицяється: сили в нього на пів удару. */
    @Override
    public boolean strike(LivingEntity target, double factor) {
        return super.strike(target, burnt > 0 ? factor * 0.5 : factor);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || super.isInvulnerableTo(source);
    }
}
