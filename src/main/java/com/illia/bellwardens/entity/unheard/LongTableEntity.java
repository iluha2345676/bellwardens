package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Довгий стіл. Частує тарілками навсібіч і кличе до себе крісла-гойдалки, щоб за ним нарешті хтось сидів. */
public final class LongTableEntity extends Unheard {
    private static final int CHAIRS = 3;
    private boolean inviting;

    public LongTableEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.LONG_TABLE);
    }

    @Override
    protected int windup() {
        return 22;
    }

    @Override
    protected int duration() {
        return 32;
    }

    @Override
    protected int cooldown() {
        return getHealth() < getMaxHealth() / 2 ? 45 : 80;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 18;
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        if (tick == 1) {
            inviting = !inviting && chairs() < CHAIRS;
            setGauge(inviting ? 1 : 0);
        }
    }

    private int chairs() {
        return level().getEntitiesOfClass(RockingChairEntity.class, getBoundingBox().inflate(24), LivingEntity::isAlive).size();
    }

    @Override
    protected void release(LivingEntity target) {
        if (!inviting) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            Vec3 way = Vec3.directionFromRotation(0, yBodyRot + (i == 0 ? 90 : -90)).scale(3);
            double ground = Targets.surface(level(), getX() + way.x, getY(), getZ() + way.z, 2, 4);
            if (Double.isNaN(ground)) {
                continue;
            }
            RockingChairEntity chair = new RockingChairEntity((EntityType<? extends Unheard>) ModEntities.UNHEARD.get(UnheardKind.ROCKING_CHAIR).get(), level());
            chair.moveTo(getX() + way.x, ground, getZ() + way.z, yBodyRot, 0);
            chair.setTarget(target);
            level().addFreshEntity(chair);
            particles(ModParticles.PAPER.get(), chair.position().add(0, 0.8, 0), 12, 0.4, 0.06);
        }
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        if (inviting || target == null || tick % 9 != 0 || tick > 27) {
            return;
        }
        // Три зміни страв, у кожній п'ять тарілок віялом.
        Vec3 way = target.position().subtract(position());
        for (int i = -2; i <= 2; i++) {
            Vec3 at = position().add(way.yRot(i * 0.3f + (tick % 18 == 0 ? 0.15f : 0))).add(0, 0.6, 0);
            UnheardShot.launch(this, Items.BOWL, position().add(0, 1.9, 0), at, 16, (float) kind().damage() * 0.55f, false);
        }
        playSound(SoundEvents.DECORATED_POT_HIT, 1.2f, 1.2f);
    }

    @Override
    protected void end() {
        setGauge(0);
    }
}
