package com.illia.bellwardens.entity.unheard;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Недобудований міст. То проходить простором наскрізь, то кидає дошки, яких йому самому бракує. */
public final class BridgeEntity extends DashingUnheard {
    private boolean throwing;

    public BridgeEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.BRIDGE);
    }

    @Override
    protected int windup() {
        return 28;
    }

    @Override
    protected int duration() {
        return 34;
    }

    @Override
    protected int cooldown() {
        return getHealth() < getMaxHealth() / 2 ? 35 : 70;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return onGround() && distanceTo(target) < 22 && hasLineOfSight(target);
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        if (tick == 1) {
            throwing = distanceTo(target) > 10 || !throwing;
            setGauge(throwing ? 1 : 0);
        }
        if (tick < windup() - 6) {
            aim(target);
        }
        if (!throwing) {
            particles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()), position().add(0, 0.2, 0), 3, 0.8, 0.05);
        }
    }

    @Override
    protected void release(LivingEntity target) {}

    @Override
    protected void act(LivingEntity target, int tick) {
        if (!throwing) {
            if (tick < 26 && dash(0.8, 1.3, 0.5) && tick > 3) {
                wave(position(), 7, 0.6f);
                rest = 0;
                throwing = true;
            } else if (tick % 6 == 0) {
                playSound(SoundEvents.STONE_BREAK, 1.5f, 0.6f);
            }
        } else if (target != null && gauge() > 0 && tick % 5 == 0 && tick <= 30) {
            // Дошки лягають віялом: перша в ціль, решта туди, куди вона могла б відійти.
            Vec3 lead = target.position().add(target.getDeltaMovement().multiply(1, 0, 1).scale(tick % 10 == 0 ? 14 : 0)).add(random.nextGaussian(), 0.4, random.nextGaussian());
            UnheardShot.launch(this, Items.OAK_PLANKS, position().add(0, 2.8, 0), lead, 20, (float) kind().damage() * 0.7f, false);
            playSound(SoundEvents.WOOD_PLACE, 1.2f, 0.7f);
        }
    }

    @Override
    protected void end() {
        setGauge(0);
    }
}
