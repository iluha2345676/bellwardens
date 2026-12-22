package com.illia.bellwardens.shard;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Уламок Першого Дзвона. Правою кнопкою його ставлять на місце в кодексі. */
public final class ShardItem extends Item {
    private final BellShard shard;

    public ShardItem(BellShard shard, Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.RARE).fireResistant());
        this.shard = shard;
    }

    public BellShard shard() {
        return shard;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            ShardManager.find(server, shard);
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(shard.promise().copy().withColor(shard.color()));
        lines.add(shard.gift().copy().withColor(0x86BEA8));
        lines.add(shard.price().copy().withColor(0xC8785A));
        lines.add(Component.translatable("tooltip.bellwardens.shard").withStyle(ChatFormatting.DARK_GRAY));
    }
}
