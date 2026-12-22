package com.illia.bellwardens.energy;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.SkillNode;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.ModNetwork;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.voiceless.HushWalk;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Підсилення тіла: сила, швидкість і стрибок за постійну витрату відгону. У Безголосого та сама клавіша вмикає німу ходу. */
public final class BodyReinforcement {
    private static final ResourceLocation MODIFIER = Bellwardens.id("body_reinforcement");

    private BodyReinforcement() {}

    public static void toggle(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.isReinforcing()) {
            stop(player);
        } else if (data.isExhausted() || data.energy() <= 0) {
            player.displayClientMessage(ResonanceManager.lacking(data), true);
        } else if (player.isAlive() && !player.isSpectator()) {
            start(player, data);
        }
    }

    private static void start(ServerPlayer player, WardenData data) {
        Meditation.stop(player);
        data.setReinforcing(true);
        if (data.isVoiceless()) {
            apply(player, Attributes.SNEAKING_SPEED, 0.35, AttributeModifier.Operation.ADD_VALUE);
            apply(player, Attributes.MOVEMENT_SPEED, 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            apply(player, Attributes.SAFE_FALL_DISTANCE, 6, AttributeModifier.Operation.ADD_VALUE);
            player.level().playSound(null, player.blockPosition(), ModSounds.VOICELESS_SLIP.get(), SoundSource.PLAYERS, 0.5f, 0.8f);
            ModNetwork.broadcastAura(player);
            return;
        }
        double power = ServerConfig.REINFORCE_POWER.get() * data.output()
                * (1 + data.bonus(SkillNode.Bonus.REINFORCE_POWER));
        apply(player, Attributes.ATTACK_DAMAGE, power, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, Attributes.MOVEMENT_SPEED, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, Attributes.JUMP_STRENGTH, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, Attributes.SAFE_FALL_DISTANCE, 3, AttributeModifier.Operation.ADD_VALUE);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 1f, 0.8f);
        ModNetwork.broadcastAura(player);
    }

    public static void stop(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (!data.isReinforcing()) {
            return;
        }
        data.setReinforcing(false);
        remove(player, Attributes.ATTACK_DAMAGE);
        remove(player, Attributes.MOVEMENT_SPEED);
        remove(player, Attributes.JUMP_STRENGTH);
        remove(player, Attributes.SNEAKING_SPEED);
        remove(player, Attributes.SAFE_FALL_DISTANCE);
        ModNetwork.broadcastAura(player);
    }

    public static void tick(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (!data.isReinforcing()) {
            return;
        }
        if (player.isSpectator()) {
            stop(player);
            return;
        }
        float cost = ServerConfig.REINFORCE_COST.get().floatValue() / 20f
                * (1 + data.bonus(SkillNode.Bonus.REINFORCE_COST));
        if (!ResonanceManager.spend(player, cost)) {
            if (data.isVoiceless()) {
                stop(player);
                return;
            }
            // Залишку вже не вистачає на тік: гравець видихнувся повністю.
            ResonanceManager.exhaust(player);
        } else if (data.isVoiceless()) {
            HushWalk.tick(player);
        }
    }

    private static void apply(ServerPlayer player, Holder<Attribute> attribute, double amount,
                              AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, operation));
        }
    }

    private static void remove(ServerPlayer player, Holder<Attribute> attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(MODIFIER);
        }
    }
}
