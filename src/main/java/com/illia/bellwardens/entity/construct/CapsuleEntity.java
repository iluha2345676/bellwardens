package com.illia.bellwardens.entity.construct;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.post.Stamps;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Капсула пневмопошти: везе господаря дугою до місця призначення й збиває ворогів на шляху. */
public final class CapsuleEntity extends AbilityEntity {
    private static final double SPEED = 1.25;
    private static final int MIN_TICKS = 6;
    private static final double BOX_RANGE = 48;
    private static final int GRACE = 5;

    private final Set<UUID> bumped = new HashSet<>();
    private Vec3 start = Vec3.ZERO;
    private Vec3 goal = Vec3.ZERO;
    private int flight;

    public CapsuleEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static void launch(AbilityContext context) {
        ServerPlayer player = context.player();
        MailboxEntity box = MailboxEntity.of(player);
        Vec3 goal = null;
        if (box != null && box.distanceTo(player) <= BOX_RANGE && box.distanceTo(player) > 2) {
            goal = free(player, box.position().add(Vec3.directionFromRotation(0, box.getYRot()).scale(-1.2)));
            goal = goal == null ? free(player, box.position()) : goal;
        }
        if (goal == null) {
            goal = free(player, Targets.aimedGround(player, context.stats().radius()));
        }
        if (goal == null) {
            goal = player.position();
        }
        CapsuleEntity capsule = new CapsuleEntity(ModEntities.CAPSULE.get(), context.level());
        capsule.init(context);
        capsule.start = player.position();
        capsule.goal = goal;
        capsule.flight = Math.max(MIN_TICKS, (int) Math.ceil(goal.distanceTo(capsule.start) / SPEED));
        capsule.setPos(player.position());
        capsule.setYRot(player.getYRot());
        context.level().addFreshEntity(capsule);
        player.stopRiding();
        player.startRiding(capsule, true);
        context.level().playSound(null, player.blockPosition(), ModSounds.POST_TUBE.get(), SoundSource.PLAYERS, 1, 1);
    }

    /** Точка, де гравець справді поміститься, або null. */
    private static Vec3 free(ServerPlayer player, Vec3 spot) {
        for (double lift = 0; lift <= 1; lift += 0.5) {
            Vec3 raised = spot.add(0, lift, 0);
            if (player.level().noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(raised))) {
                return raised;
            }
        }
        return null;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > flight || owner.getVehicle() != this) {
            arrive(owner);
            return;
        }
        double t = (double) tickCount / flight;
        double arc = Math.sin(Math.PI * t) * Math.min(3, flight * 0.12);
        Vec3 next = start.lerp(goal, t).add(0, arc, 0);
        Vec3 way = next.subtract(position());
        setYRot((float) Math.toDegrees(-Mth.atan2(way.x, way.z)));
        setPos(next);
        owner.fallDistance = 0;
        for (LivingEntity target : Targets.enemiesAround(owner, position(), 1.5, 2)) {
            if (bumped.add(target.getUUID())) {
                Targets.hurt(owner, this, target, damage);
                Stamps.mark(owner, target);
                Targets.push(target, target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.7).add(0, 0.3, 0));
            }
        }
    }

    private void arrive(ServerPlayer owner) {
        if (owner.getVehicle() == this) {
            owner.stopRiding();
        }
        owner.teleportTo(goal.x, goal.y, goal.z);
        owner.fallDistance = 0;
        owner.invulnerableTime = Math.max(owner.invulnerableTime, GRACE);
        ((ServerLevel) level()).sendParticles(ModParticles.PAPER.get(), goal.x, goal.y + 1, goal.z, 16, 0.4, 0.6, 0.4, 0.12);
        level().playSound(null, BlockPos.containing(goal), ModSounds.POST_BOX.get(), SoundSource.PLAYERS, 1, 1.3f);
        discard();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return goal.equals(Vec3.ZERO) ? position() : goal;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
