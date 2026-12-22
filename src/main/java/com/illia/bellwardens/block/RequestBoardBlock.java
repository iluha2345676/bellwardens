package com.illia.bellwardens.block;

import com.illia.bellwardens.entity.folk.Talk;
import com.illia.bellwardens.registry.ModSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Стіна прохань: берестяні бирки, на яких люди пишуть, чого їм бракує. Працює будь-де, навіть удома. */
public final class RequestBoardBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<RequestBoardBlock> CODEC = simpleCodec(RequestBoardBlock::new);
    private static final VoxelShape ALONG_X = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape ALONG_Z = box(6, 0, 0, 10, 16, 16);

    public RequestBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<RequestBoardBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            level.playSound(null, pos, ModSounds.CODEX_OPEN.get(), SoundSource.BLOCKS, 0.6f, 1.3f);
            Talk.open(server, null, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
