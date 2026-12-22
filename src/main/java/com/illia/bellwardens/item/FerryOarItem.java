package com.illia.bellwardens.item;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;

/** Весло перевізника: дістає далі й відсуває. Прийом відштовхує гравця від того місця, куди він дивиться. */
public final class FerryOarItem extends WardenWeapon {
    private static final double SHOVE = 1.35;
    private static final int LIGHT_FALL = 60;

    public FerryOarItem(Properties properties) {
        super(properties, SwordItem.createAttributes(BRONZE, 7.5f - 1 - BRONZE.getAttackDamageBonus(), 1.0f - 4)
                .withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(Bellwardens.id("oar_reach"), 1.25,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .withModifierAdded(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(Bellwardens.id("oar_shove"), 0.8,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND), 9, 70);
    }

    /** У воді та під дощем весло вдома. */
    @Override
    public float strike(ServerPlayer player, LivingEntity target, ItemStack stack) {
        return player.isInWaterOrRain() || target.isInWaterOrRain() ? 1.25f : 1;
    }

    @Override
    protected void activate(ServerPlayer player, ItemStack stack) {
        Vec3 look = player.getLookAngle();
        Vec3 push = look.scale(-SHOVE);
        player.setDeltaMovement(push.x, Math.max(0.35, push.y), push.z);
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LIGHT_FALL, 0, false, false, true));
        Vec3 front = player.position().add(look.multiply(2, 0, 2));
        for (LivingEntity target : Targets.foesAround(player, front, 2.6, 2.5)) {
            Targets.hurt(player, Targets.PEAL, player, target, power(player, stack, 5));
            Targets.push(target, look.multiply(0.9, 0, 0.9).add(0, 0.3, 0));
        }
        player.serverLevel().sendParticles(ModParticles.FOAM.get(), front.x, front.y + 0.3, front.z, 26, 0.7, 0.2, 0.7, 0.12);
        player.level().playSound(null, player.blockPosition(), ModSounds.OAR_SHOVE.get(), SoundSource.PLAYERS, 1, 1);
    }
}
