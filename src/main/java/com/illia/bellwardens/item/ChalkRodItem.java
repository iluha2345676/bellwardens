package com.illia.bellwardens.item;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.PlotEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Крейда землеміра: три позначки на землі замикають ділянку, з якої ворог не вийде без кари. */
public final class ChalkRodItem extends WardenWeapon {
    public static final double REACH = 14;

    public ChalkRodItem(Properties properties) {
        super(properties, 5, 1.9f, 6, 12);
    }

    @Override
    public float strike(ServerPlayer player, LivingEntity target, ItemStack stack) {
        return PlotEntity.holds(player, target) ? 1.2f : 1;
    }

    @Override
    protected void activate(ServerPlayer player, ItemStack stack) {
        PlotEntity plot = PlotEntity.unfinished(player);
        Vec3 spot = Targets.aimedGround(player, REACH);
        if (plot == null) {
            player.level().addFreshEntity(PlotEntity.create(player, spot, power(player, stack, 1)));
        } else {
            plot.mark(spot);
        }
    }
}
