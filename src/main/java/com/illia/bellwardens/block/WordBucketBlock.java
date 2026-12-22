package com.illia.bellwardens.block;

import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.Wayfinder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Відро для слів. Киньте в нього дзвінець, і криниця шепне, куди йти. Відповідає раз на день. */
public final class WordBucketBlock extends Block {
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 11, 13);

    public WordBucketBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.RAW_CHIME.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer server) {
            if (QuestLog.get(server).askWell(level.getDayTime() / 24000)) {
                stack.consume(1, player);
                level.playSound(null, pos, ModSounds.WELL_ANSWER.get(), SoundSource.BLOCKS, 1.5f, 1);
                RingOptions.send(server.serverLevel(), Vec3.atBottomCenterOf(pos), RingOptions.PATINA, 5);
                ResonanceManager.giveXp(server, 15);
                Wayfinder.tell(server);
            } else {
                server.displayClientMessage(Component.translatable("message.bellwardens.well_tomorrow"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        player.displayClientMessage(Component.translatable("message.bellwardens.well_hint"), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
