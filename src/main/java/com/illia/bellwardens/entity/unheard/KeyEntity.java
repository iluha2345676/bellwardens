package com.illia.bellwardens.entity.unheard;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Нічий ключ. Зачиняє за людьми двері, а в бою замикає річ у руці, і нею якийсь час не скористатися. */
public final class KeyEntity extends FlyingUnheard {
    private static final int LOCK = 50;
    private boolean turned;

    public KeyEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.KEY);
    }

    @Override
    protected int windup() {
        return 12;
    }

    @Override
    protected int duration() {
        return 18;
    }

    @Override
    protected int cooldown() {
        return 70;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 7;
    }

    @Override
    protected Vec3 hover(LivingEntity target) {
        double angle = tickCount * 0.09 + getId();
        return target.getEyePosition().add(Math.cos(angle) * 3, 0.4 + Math.sin(tickCount * 0.13) * 0.5, Math.sin(angle) * 3);
    }

    @Override
    protected void prepare(LivingEntity target, int tick) {
        setDeltaMovement(getDeltaMovement().scale(0.7));
    }

    @Override
    protected void release(LivingEntity target) {
        turned = false;
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        if (target == null || turned) {
            return;
        }
        steer(target.getEyePosition().subtract(0, 0.5, 0), 0.75);
        if (getBoundingBox().inflate(0.35).intersects(target.getBoundingBox())) {
            turned = true;
            setDeltaMovement(getDeltaMovement().scale(-0.8).add(0, 0.2, 0));
            if (strike(target, 1) && target instanceof Player player && !player.getMainHandItem().isEmpty()) {
                player.getCooldowns().addCooldown(player.getMainHandItem().getItem(), LOCK);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 40 != 0 || getTarget() != null) {
            return;
        }
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), 3, 2, 3)) {
            BlockState state = level().getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door && door.isOpen(state) && door.type().canOpenByHand()) {
                door.setOpen(this, level(), state, pos.immutable(), false);
                return;
            }
        }
    }
}
