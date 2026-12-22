package com.illia.bellwardens.item;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.HungLanternEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Ліхтар проводжатого: палицю можна встромити в землю, і в колі її світла ворогам дістається більше. */
public final class GuideLanternItem extends WardenWeapon {
    public GuideLanternItem(Properties properties) {
        super(properties, 5.5f, 1.6f, 14, 300);
    }

    /** У темряві ліхтар б'є сильніше: там його світло потрібніше. */
    @Override
    public float strike(ServerPlayer player, LivingEntity target, ItemStack stack) {
        return player.level().getMaxLocalRawBrightness(target.blockPosition()) < 7 ? 1.15f : 1;
    }

    @Override
    protected void activate(ServerPlayer player, ItemStack stack) {
        player.level().getEntitiesOfClass(HungLanternEntity.class, player.getBoundingBox().inflate(48), lantern -> lantern.isOwnedBy(player))
                .forEach(Entity::discard);
        player.level().addFreshEntity(HungLanternEntity.create(player, Targets.aimedGround(player, 8)));
    }
}
