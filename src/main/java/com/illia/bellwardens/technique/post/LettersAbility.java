package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.LetterEntity;
import com.illia.bellwardens.registry.ModSounds;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Листи: три конверти розлітаються й завертають до адресатів. */
public final class LettersAbility extends PostAbility {
    private static final int COUNT = 3;
    private static final float FAN = 24;

    public LettersAbility(int slot) {
        super(slot, Gesture.DEAL);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        for (int i = 0; i < COUNT; i++) {
            Vec3 look = Vec3.directionFromRotation(player.getXRot() - 6, player.getYRot() + (i - COUNT / 2) * FAN);
            Vec3 start = player.getEyePosition().add(look.scale(0.6)).add(0, -0.3, 0);
            LivingEntity target = aim(player, i);
            context.level().addFreshEntity(LetterEntity.create(player, start, look, target, context.damage()));
        }
        context.level().playSound(null, player.blockPosition(), ModSounds.POST_LETTER.get(), SoundSource.PLAYERS, 1, 1);
    }

    /** Конверти ділять між собою адресатів, що стоять перед гравцем: спершу позначених, потім решту ворогів. */
    private static LivingEntity aim(ServerPlayer player, int index) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        List<LivingEntity> seen = Targets.enemiesAround(player, player.position(), 24, 14).stream()
                .filter(target -> target.getEyePosition().subtract(eye).normalize().dot(look) > (Stamps.isStamped(target) ? 0 : 0.85))
                .sorted(Comparator.comparing((LivingEntity target) -> !Stamps.isStamped(target))
                        .thenComparingDouble(target -> target.distanceToSqr(player)))
                .toList();
        return seen.isEmpty() ? null : seen.get(index % Math.min(COUNT, seen.size()));
    }
}
