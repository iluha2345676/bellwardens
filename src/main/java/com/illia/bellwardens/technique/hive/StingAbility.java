package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.BeeEntity;
import com.illia.bellwardens.registry.ModSounds;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Жалючка: три бджоли летять у ціль. Без рою прилітає лише одна дика. */
public final class StingAbility extends HiveAbility {
    private static final int BEES = 3;

    public StingAbility(int slot) {
        super(slot, Gesture.POINT);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        List<LivingEntity> seen = BeeEntity.inSight(player, context.stats().radius());
        int count = Math.max(1, Swarm.send(player, BEES));
        for (int i = 0; i < count; i++) {
            Vec3 way = Vec3.directionFromRotation(player.getXRot() - 10, player.getYRot() + (i - (count - 1) / 2f) * 26);
            context.level().addFreshEntity(BeeEntity.sting(player, player.getEyePosition().add(way.scale(0.8)), way,
                    seen.isEmpty() ? null : seen.get(i % Math.min(BEES, seen.size())), context.damage()));
        }
        context.level().playSound(null, player.blockPosition(), ModSounds.HIVE_BUZZ.get(), SoundSource.PLAYERS, 1, 1.2f);
    }
}
