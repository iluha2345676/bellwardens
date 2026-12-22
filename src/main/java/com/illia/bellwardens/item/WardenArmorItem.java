package com.illia.bellwardens.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Предмет строю: крім захисту, рахується до властивостей набору. */
public final class WardenArmorItem extends ArmorItem implements VoicedItem {
    public WardenArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    /** Скільки предметів одного строю зараз на гравцеві. */
    public static int worn(LivingEntity wearer, Holder<ArmorMaterial> material) {
        int count = 0;
        for (ItemStack stack : wearer.getArmorSlots()) {
            if (stack.getItem() instanceof WardenArmorItem armor && armor.getMaterial().is(material)) {
                count++;
            }
        }
        return count;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        VoicedItem.describe(stack, lines);
        String set = "set.bellwardens." + getMaterial().unwrapKey().orElseThrow().location().getPath();
        lines.add(Component.translatable(set + ".two").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(set + ".four").withColor(0x86BEA8));
    }
}
