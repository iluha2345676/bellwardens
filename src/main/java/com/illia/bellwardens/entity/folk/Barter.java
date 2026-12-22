package com.illia.bellwardens.entity.folk;

import com.illia.bellwardens.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Обмін: одна річ на іншу, без рівнів і щоденних обмежень. */
public record Barter(Supplier<ItemStack> cost, Supplier<ItemStack> result) {
    private static Barter of(ItemLike cost, int amount, ItemLike result, int count) {
        return new Barter(() -> new ItemStack(cost, amount), () -> new ItemStack(result, count));
    }

    public static List<Barter> of(FolkKind kind) {
        return switch (kind) {
            case ODARKA -> List.of(of(Items.COPPER_INGOT, 12, ModItems.RAW_CHIME, 2), of(Items.EMERALD, 3, ModItems.BELL_BRONZE_INGOT, 1),
                    of(ModItems.BELL_BRONZE_INGOT, 4, Items.BELL, 1), of(ModItems.BELL_BRONZE_INGOT, 2, ModItems.BELL_MOULD, 1));
            case YUKHYM -> List.of(of(Items.PAPER, 6, ModItems.REQUEST_BOARD, 1));
            case MOKRYNA -> List.of(of(Items.WHITE_WOOL, 2, ModItems.QUIET_YARN, 1), of(Items.WHEAT, 6, Items.BREAD, 4), of(Items.EMERALD, 1, Items.GOLDEN_CARROT, 4));
            case SAVA -> List.of(of(ModItems.RAW_CHIME, 1, ModItems.QUIET_YARN, 2), of(Items.EMERALD, 4, Items.NAME_TAG, 1), of(Items.BREAD, 3, ModItems.RAW_CHIME, 1));
            case HNAT -> List.of(of(Items.EMERALD, 1, ModItems.SALT_BRICKS, 8), of(Items.COOKED_BEEF, 2, Items.TORCH, 16), of(Items.EMERALD, 2, ModItems.SALT_LAMP, 2));
        };
    }

    public boolean canPay(Player player) {
        ItemStack price = cost.get();
        return player.isCreative() || player.getInventory().countItem(price.getItem()) >= price.getCount();
    }

    /** Забирає плату й віддає річ. Повертає false, якщо плати бракує. */
    public boolean trade(ServerPlayer player) {
        if (!canPay(player)) {
            return false;
        }
        ItemStack price = cost.get();
        if (!player.isCreative()) {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(price.getItem()), price.getCount(), player.inventoryMenu.getCraftSlots());
        }
        ItemHandlerHelper.giveItemToPlayer(player, result.get());
        return true;
    }
}
