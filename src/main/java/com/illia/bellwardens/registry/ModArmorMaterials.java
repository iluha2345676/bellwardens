package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Два строї броні: легкий дзвонарський і важкий ливарницький. */
public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, Bellwardens.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> RINGER = MATERIALS.register("ringer",
            () -> material("ringer", 2, 4, 5, 2, 18, 0.5f, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(ItemTags.WOOL)));
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FOUNDER = MATERIALS.register("founder",
            () -> material("founder", 3, 6, 7, 3, 9, 1.5f, 0.05f, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(ModItems.BELL_BRONZE_INGOT)));

    private ModArmorMaterials() {}

    private static ArmorMaterial material(String name, int boots, int legs, int chest, int head, int enchantment, float toughness, float knockback,
                                          Holder<SoundEvent> sound, Supplier<Ingredient> repair) {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, boots, ArmorItem.Type.LEGGINGS, legs, ArmorItem.Type.CHESTPLATE, chest,
                ArmorItem.Type.HELMET, head, ArmorItem.Type.BODY, chest), enchantment, sound, repair,
                List.of(new ArmorMaterial.Layer(Bellwardens.id(name))), toughness, knockback);
    }
}
