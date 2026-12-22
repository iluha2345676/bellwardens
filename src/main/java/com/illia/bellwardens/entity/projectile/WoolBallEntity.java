package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Клубок вовни. Летить дугою, розмотує за собою нитку, а влучивши, обмотує ворога й глушить його. */
public final class WoolBallEntity extends AbilityEntity {
    private static final double SPEED = 1.25;
    private static final int LIFE = 40;

    private int muffle;

    public WoolBallEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static WoolBallEntity create(AbilityContext context) {
        WoolBallEntity ball = new WoolBallEntity(ModEntities.WOOL_BALL.get(), context.level());
        ball.init(context);
        ball.muffle = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 from = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.25, 0);
        ball.moveTo(from.x, from.y, from.z, player.getYRot(), 0);
        ball.setDeltaMovement(player.getLookAngle().scale(SPEED).add(0, 0.08, 0));
        context.level().playSound(null, player.blockPosition(), ModSounds.VOICELESS_WOOL.get(), SoundSource.PLAYERS, 0.8f, 1.1f);
        return ball;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        Vec3 next = position().add(getDeltaMovement());
        HitResult wall = level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = wall.getLocation();
        LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), end).inflate(0.45),
                entity -> Targets.canHurt(owner, entity)).stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(this))).orElse(null);
        if (target != null) {
            wrap(owner, target);
        } else if (wall.getType() != HitResult.Type.MISS || tickCount > LIFE) {
            burst(end);
        } else {
            setPos(next);
            setDeltaMovement(getDeltaMovement().add(0, -0.03, 0));
        }
    }

    private void wrap(ServerPlayer owner, LivingEntity target) {
        Targets.hurt(owner, this, target, damage);
        // На гравцях вата тримається вдвічі менше.
        target.addEffect(new MobEffectInstance(ModEffects.MUFFLED, target instanceof Player ? muffle / 2 : muffle, 0, false, true, true), owner);
        if (target instanceof Mob mob && !(mob instanceof BrokenWordEntity)) {
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
            mob.getNavigation().stop();
        }
        burst(target.getBoundingBox().getCenter());
    }

    private void burst(Vec3 at) {
        ((ServerLevel) level()).sendParticles(ModParticles.LINT.get(), at.x, at.y, at.z, 20, 0.3, 0.4, 0.3, 0.05);
        level().playSound(null, blockPosition(), ModSounds.VOICELESS_WOOL.get(), SoundSource.PLAYERS, 1, 0.8f);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
