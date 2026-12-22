package com.illia.bellwardens.item;

import com.illia.bellwardens.registry.ModComponents;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/** Питає Curios, чи надіта прикраса, і стежить за її відпочинком. */
public final class Trinkets {
    private Trinkets() {}

    public static ItemStack find(Player player, ItemLike trinket) {
        return CuriosApi.getCuriosInventory(player).flatMap(slots -> slots.findFirstCurio(trinket.asItem()))
                .map(SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    public static boolean has(Player player, ItemLike trinket) {
        return !find(player, trinket).isEmpty();
    }

    /** Використовує прикрасу, якщо вона надіта й відпочила. */
    public static boolean trigger(ServerPlayer player, ItemLike trinket, int rest) {
        ItemStack stack = find(player, trinket);
        long now = player.level().getGameTime();
        if (stack.isEmpty() || now < stack.getOrDefault(ModComponents.UNTIL, 0L)) {
            return false;
        }
        stack.set(ModComponents.UNTIL, now + rest);
        player.playNotifySound(ModSounds.GEAR_BELLS.get(), SoundSource.PLAYERS, 0.7f, 1.3f);
        return true;
    }
}
