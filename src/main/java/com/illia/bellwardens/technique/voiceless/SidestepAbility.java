package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Обминути: Безголосий прослизає повз ворога й опиняється в нього за спиною. Без цілі просто ковзає вперед. */
public final class SidestepAbility extends VoicelessAbility {
    private static final int LOST_TICKS = 25;

    public SidestepAbility(int slot) {
        super(slot, Gesture.SLIP);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        Vec3 from = player.position();
        LivingEntity target = ProjectileUtil.getHitResultOnViewVector(player,
                e -> e instanceof LivingEntity living && Targets.canHurt(player, living), context.radius())
                instanceof EntityHitResult hit ? (LivingEntity) hit.getEntity() : null;
        Vec3 spot = target == null ? ahead(player, context.radius() * 0.5) : behind(player, target);
        if (spot == null) {
            player.displayClientMessage(Component.translatable("message.bellwardens.no_room"), true);
            return;
        }
        float turn = target == null ? player.getYRot() : target.getYHeadRot();
        player.connection.teleport(spot.x, spot.y, spot.z, turn, target == null ? player.getXRot() : 5);
        player.resetFallDistance();
        // Прослизнути повз означає лишитися непоміченим: ворог на мить втрачає господаря з очей.
        if (target instanceof Mob mob && !(mob instanceof BrokenWordEntity)) {
            HushWalk.forget(mob);
            mob.addEffect(new MobEffectInstance(ModEffects.MUFFLED, LOST_TICKS, 0, false, false, false));
        }
        for (int i = 0; i <= 8; i++) {
            Vec3 at = from.lerp(spot, i / 8.0).add(0, 0.9, 0);
            context.level().sendParticles(ModParticles.LINT.get(), at.x, at.y, at.z, 3, 0.15, 0.4, 0.15, 0.01);
        }
        context.level().playSound(null, player.blockPosition(), ModSounds.VOICELESS_SLIP.get(), SoundSource.PLAYERS, 0.7f, 1);
    }

    private static Vec3 behind(ServerPlayer player, LivingEntity target) {
        for (int turn = 0; turn < 5; turn++) {
            float angle = target.getYHeadRot() + 180 + (turn % 2 == 0 ? 25 : -25) * ((turn + 1) / 2);
            Vec3 way = Vec3.directionFromRotation(0, angle).scale(target.getBbWidth() / 2 + 1.1);
            Vec3 spot = free(player, target.position().add(way));
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    private static Vec3 ahead(ServerPlayer player, double reach) {
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 best = null;
        for (double step = 0.5; step <= reach; step += 0.5) {
            Vec3 spot = free(player, player.position().add(way.scale(step)));
            if (spot == null) {
                break;
            }
            best = spot;
        }
        return best;
    }

    /** Місце на землі, де гравець уміщається, або null. */
    private static Vec3 free(ServerPlayer player, Vec3 near) {
        double ground = Targets.surface(player.level(), near.x, near.y, near.z, 1, 3);
        if (Double.isNaN(ground)) {
            return null;
        }
        Vec3 spot = new Vec3(near.x, ground, near.z);
        return player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(spot)) ? spot : null;
    }
}
