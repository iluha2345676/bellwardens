package com.illia.bellwardens.item;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModComponents;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Флюгер: удар за вітром сильніший, проти вітру слабший. Прийом повертає вітер туди, куди дивиться гравець. */
public final class WeathervaneItem extends WardenWeapon {
    private static final float WITH_WIND = 1.35f;
    private static final float AGAINST = 0.9f;
    /** Косинус кута, у межах якого удар вважається «за вітром». */
    public static final float ANGLE = 0.7f;
    private static final int HOLD = 200;
    private static final double GUST = 9;

    public WeathervaneItem(Properties properties) {
        super(properties, 6, 1.7f, 16, 240);
    }

    @Override
    public float strike(ServerPlayer player, LivingEntity target, ItemStack stack) {
        float along = Wind.along(player.getYRot(), Wind.yaw(player.level(), stack));
        return along > ANGLE ? WITH_WIND : along < -ANGLE ? AGAINST : 1;
    }

    @Override
    protected void activate(ServerPlayer player, ItemStack stack) {
        stack.set(ModComponents.WIND, Math.round(Mth.wrapDegrees(player.getYRot())));
        stack.set(ModComponents.UNTIL, player.level().getGameTime() + HOLD);
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        for (LivingEntity target : Targets.foesAround(player, player.position(), GUST, 3)) {
            Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            if (way.dot(look) > 0.6) {
                Targets.push(target, look.scale(1.3).add(0, 0.3, 0));
            }
        }
        for (int i = 0; i < 26; i++) {
            Vec3 from = player.position().add(look.scale(0.5 + i * 0.12)).add(look.yRot(Mth.HALF_PI).scale(player.getRandom().nextDouble() * 3 - 1.5));
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, from.x, from.y + 0.4 + player.getRandom().nextDouble() * 1.4, from.z,
                    0, look.x, 0.05, look.z, 0.7);
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.VANE_GUST.get(), SoundSource.PLAYERS, 1, 1);
    }
}
