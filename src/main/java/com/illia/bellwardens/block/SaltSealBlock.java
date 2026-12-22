package com.illia.bellwardens.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Соляна плівка: замуровує прохід, поки відлунник не почує відповіді. Кайло її не бере. */
public final class SaltSealBlock extends Block {
    public SaltSealBlock(Properties properties) {
        super(properties);
    }

    /** Розсипає всю плівку довкола точки. Повертає, скільки блоків зникло. */
    public static int dissolve(ServerLevel level, BlockPos center, int reach) {
        int gone = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -5, -reach), center.offset(reach, 5, reach))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SaltSealBlock) {
                level.removeBlock(pos, false);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.05);
                gone++;
            }
        }
        return gone;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState near, Direction side) {
        return near.is(this) || super.skipRendering(state, near, side);
    }
}
