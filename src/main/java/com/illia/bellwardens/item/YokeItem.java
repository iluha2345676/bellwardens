package com.illia.bellwardens.item;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModComponents;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Коромисло: кожен удар по іншому ворогові додає води у відра, а прийом вихлюпує все довкола. */
public final class YokeItem extends WardenWeapon {
    public static final int FULL = 4;

    public YokeItem(Properties properties) {
        super(properties, 6.5f, 1.3f, 10, 60);
    }

    @Override
    public float strike(ServerPlayer player, LivingEntity target, ItemStack stack) {
        if (stack.getOrDefault(ModComponents.LAST_TARGET, -1) != target.getId()) {
            stack.set(ModComponents.LAST_TARGET, target.getId());
            stack.set(ModComponents.WATER, Math.min(FULL, water(stack) + 1));
        }
        return 1;
    }

    public static int water(ItemStack stack) {
        return stack.getOrDefault(ModComponents.WATER, 0);
    }

    @Override
    protected boolean isReady(ServerPlayer player, ItemStack stack) {
        if (water(stack) == 0) {
            player.displayClientMessage(Component.translatable("message.bellwardens.yoke_empty"), true);
        }
        return water(stack) > 0;
    }

    @Override
    protected void activate(ServerPlayer player, ItemStack stack) {
        int water = water(stack);
        float radius = 2.2f + 0.6f * water;
        stack.set(ModComponents.WATER, 0);
        stack.remove(ModComponents.LAST_TARGET);
        player.clearFire();
        for (LivingEntity target : Targets.foesAround(player, player.position(), radius, 2)) {
            Targets.hurt(player, Targets.PEAL, player, target, power(player, stack, 2 + 2 * water));
            Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            Targets.push(target, away.scale(0.35 + 0.15 * water).add(0, 0.25, 0));
            target.clearFire();
        }
        for (int i = 0; i < 24; i++) {
            Vec3 way = Vec3.directionFromRotation(0, i * 15);
            player.serverLevel().sendParticles(ModParticles.DROPLET.get(), player.getX() + way.x, player.getY() + 0.9, player.getZ() + way.z,
                    0, way.x, 0.5, way.z, 0.12 * radius);
        }
        RingOptions.send(player.serverLevel(), player.position(), RingOptions.PATINA, radius);
        player.level().playSound(null, player.blockPosition(), ModSounds.YOKE_SPILL.get(), SoundSource.PLAYERS, 1, 1.2f - 0.08f * water);
    }
}
