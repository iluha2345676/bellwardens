package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Корозія: хмара іржавого пилу роз'їдає броню тих, хто попереду. */
public final class CorrosionAbility extends RustAbility {
    /** Косинус половини кута, під яким розлітається пил. */
    private static final double CONE = 0.7;

    public CorrosionAbility(int slot) {
        super(slot, Gesture.GRATE);
    }

    @Override
    protected void build(AbilityContext context) {
        ServerPlayer player = context.player();
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        float reach = context.radius();
        for (LivingEntity target : Targets.enemiesAround(player, player.position(), reach, 3)) {
            Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            if (way.dot(look) > CONE) {
                Targets.hurt(player, player, target, context.damage());
                Metal.corrode(player, target, context.stats().duration());
            }
        }
        for (int step = 1; step <= reach; step++) {
            Vec3 spot = player.position().add(look.scale(step)).add(0, 1, 0);
            double wide = step * 0.28;
            context.level().sendParticles(ModParticles.RUST.get(), spot.x, spot.y, spot.z, 6 + step, wide, 0.5, wide, 0.03);
        }
        context.level().playSound(null, player.blockPosition(), ModSounds.RUST_CORRODE.get(), SoundSource.PLAYERS, 1, 1);
    }
}
