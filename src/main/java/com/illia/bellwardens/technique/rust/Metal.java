package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;

/** Що магніт вважає металом: залізні істоти, ті, хто в обладунку, і ті, кого вже вкрила іржа. */
public final class Metal {
    private Metal() {}

    public static boolean isMetal(LivingEntity target) {
        if (target instanceof IronGolem || target.hasEffect(ModEffects.CORRODED)) {
            return true;
        }
        for (ItemStack stack : target.getArmorSlots()) {
            if (stack.getItem() instanceof ArmorItem armor && !armor.getMaterial().is(ArmorMaterials.LEATHER)
                    && !armor.getMaterial().is(ArmorMaterials.TURTLE)) {
                return true;
            }
        }
        return false;
    }

    /** Іржа роз'їдає броню на певний час. Самого обладунка вона не псує. */
    public static void corrode(ServerPlayer owner, LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(ModEffects.CORRODED, ticks, 0, false, false, true), owner);
    }
}
