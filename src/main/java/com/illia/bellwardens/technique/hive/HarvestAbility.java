package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.BeeEntity;
import com.illia.bellwardens.registry.ModSounds;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Медозбір: бджоли облітають ворогів і квіти поруч і приносять мед, що лікує й повертає відгін. */
public final class HarvestAbility extends HiveAbility {
    private static final int BEES = 4;

    public HarvestAbility(int slot) {
        super(slot, Gesture.GATHER);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        double radius = context.stats().radius();
        List<LivingEntity> foes = Targets.foesAround(player, player.position(), radius, 6);
        List<Vec3> flowers = Flowers.near(player.level(), player.blockPosition(), (int) radius, BEES);
        int count = Math.max(1, Swarm.send(player, BEES));
        for (int i = 0; i < count; i++) {
            LivingEntity foe = i < foes.size() ? foes.get(i) : null;
            Vec3 flower = foe == null && !flowers.isEmpty() ? flowers.get(i % flowers.size()) : null;
            Vec3 way = Vec3.directionFromRotation(-35, player.getYRot() + i * 360f / count);
            context.level().addFreshEntity(BeeEntity.harvest(player, player.position().add(0, 1.4, 0), way, foe, flower, context.damage()));
        }
        context.level().playSound(null, player.blockPosition(), ModSounds.HIVE_BUZZ.get(), SoundSource.PLAYERS, 1, 0.9f);
    }
}
