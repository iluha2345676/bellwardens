package com.illia.bellwardens.block;

import com.illia.bellwardens.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Відлунник: соляна брила, у якій застряг чийсь стук. Він стукає кілька разів і чекає, що йому відповідять так само. */
public final class EchoStoneBlock extends BaseEntityBlock {
    /** Чекає дотику, стукає сам, слухає або вже отримав відповідь. */
    public enum Phase implements StringRepresentable {
        STILL, KNOCKING, LISTENING, ANSWERED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final MapCodec<EchoStoneBlock> CODEC = simpleCodec(EchoStoneBlock::new);
    public static final EnumProperty<Phase> PHASE = EnumProperty.create("phase", Phase.class);

    public EchoStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PHASE, Phase.STILL));
    }

    public static int light(BlockState state) {
        return switch (state.getValue(PHASE)) {
            case STILL -> 3;
            case KNOCKING -> 6;
            case LISTENING -> 9;
            case ANSWERED -> 13;
        };
    }

    @Override
    protected MapCodec<EchoStoneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PHASE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof EchoStoneBlockEntity echo) {
            echo.knock(server);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EchoStoneBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.ECHO_STONE.get(), (at, pos, now, echo) -> echo.tick());
    }
}
