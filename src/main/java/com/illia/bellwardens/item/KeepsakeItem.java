package com.illia.bellwardens.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Загублена річ, на яку хтось чекає. Сама не робить нічого, лише пам'ятає, чия вона. */
public final class KeepsakeItem extends Item {
    private final String name;

    public KeepsakeItem(String name, Properties properties) {
        super(properties.stacksTo(1));
        this.name = name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.bellwardens." + name + ".desc").withColor(0xE9C98A));
    }
}
