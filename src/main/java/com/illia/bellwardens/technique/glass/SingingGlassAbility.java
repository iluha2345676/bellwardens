package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Спів келиха: чиста нота, від якої дзвенять скалки у ворогах і лускає все скло гравця поруч. */
public final class SingingGlassAbility extends GlassAbility {
    private static final int COLOR = 0xBFF2EC;

    public SingingGlassAbility(int slot) {
        super(slot, Gesture.RIM);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        float radius = context.stats().radius();
        for (Entity entity : context.level().getEntities(player, player.getBoundingBox().inflate(radius),
                e -> e instanceof Fragile glass && glass.belongsTo(player))) {
            ((Fragile) entity).shatter(player);
        }
        for (LivingEntity target : Targets.enemiesAround(player, player.position(), radius, radius)) {
            int shards = Shards.count(target);
            if (shards > 0) {
                target.removeEffect(ModEffects.SHARDS);
                target.invulnerableTime = 0;
                Targets.hurt(player, null, target, context.damage() * shards);
                context.level().sendParticles(ModParticles.SHARD.get(), target.getX(), target.getY(0.6), target.getZ(),
                        shards * 8, 0.3, 0.4, 0.3, 0.3);
            }
        }
        RingOptions.send(context.level(), player.position().add(0, 0.2, 0), COLOR, radius);
        RingOptions.send(context.level(), player.position().add(0, 1.2, 0), COLOR, radius * 0.6f);
        context.level().playSound(null, player.blockPosition(), ModSounds.GLASS_SING.get(), SoundSource.PLAYERS, 1.5f, 1);
    }
}
