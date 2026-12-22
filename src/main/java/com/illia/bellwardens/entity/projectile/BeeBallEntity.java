package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Клубок рою. Осідає на ворогові, жалить кілька секунд, а тоді або коли той упаде, шукає наступного поруч. */
public final class BeeBallEntity extends AbilityEntity {
    private static final EntityDataAccessor<Integer> HOST =
            SynchedEntityData.defineId(BeeBallEntity.class, EntityDataSerializers.INT);
    private static final double SPEED = 0.7;
    private static final double HOP_RANGE = 9;
    private static final int STING_INTERVAL = 8;
    private static final int SEARCH_TICKS = 30;

    private LivingEntity goal;
    private UUID last;
    private int hops;
    private int stay;
    private int settledAt;
    private int lostAt;

    public BeeBallEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static BeeBallEntity create(AbilityContext context, int hops) {
        BeeBallEntity ball = new BeeBallEntity(ModEntities.BEE_BALL.get(), context.level());
        ball.init(context);
        ball.hops = hops;
        ball.stay = context.stats().duration();
        ServerPlayer player = context.player();
        List<LivingEntity> seen = BeeEntity.inSight(player, context.stats().radius());
        ball.goal = seen.isEmpty() ? null : seen.getFirst();
        ball.setPos(player.getEyePosition().add(player.getLookAngle()));
        ball.setDeltaMovement(player.getLookAngle().scale(SPEED));
        context.level().playSound(null, player.blockPosition(), ModSounds.HIVE_SWARM.get(), SoundSource.PLAYERS, 1.2f, 1);
        return ball;
    }

    /** Ворог, на якому сидить рій, або null у польоті. */
    public LivingEntity host() {
        return level().getEntity(entityData.get(HOST)) instanceof LivingEntity host ? host : null;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        LivingEntity host = host();
        if (host != null) {
            feed(owner, host);
        } else if (goal != null && Targets.canHurt(owner, goal)) {
            Vec3 body = goal.position().add(0, goal.getBbHeight() * 0.6, 0);
            Vec3 way = body.subtract(position());
            setPos(position().add(way.normalize().scale(Math.min(SPEED, way.length()))));
            if (way.length() < 0.9) {
                entityData.set(HOST, goal.getId());
                settledAt = tickCount;
            }
        } else {
            search(owner);
        }
    }

    private void feed(ServerPlayer owner, LivingEntity host) {
        setPos(host.position().add(0, host.getBbHeight() * 0.6, 0));
        if (!Targets.canHurt(owner, host) || tickCount - settledAt > stay) {
            leave(host);
            return;
        }
        if ((tickCount - settledAt) % STING_INTERVAL == 0) {
            host.invulnerableTime = 0;
            Vec3 speed = host.getDeltaMovement();
            Targets.hurt(owner, this, host, damage);
            // Укуси не відкидають, інакше рій сам гнав би ворога геть.
            host.setDeltaMovement(speed);
            level().playSound(null, blockPosition(), ModSounds.HIVE_STING.get(), SoundSource.PLAYERS, 0.5f, 0.9f + random.nextFloat() * 0.4f);
        }
    }

    private void leave(LivingEntity host) {
        entityData.set(HOST, -1);
        last = host.getUUID();
        goal = null;
        lostAt = tickCount;
        if (hops-- <= 0) {
            ((ServerLevel) level()).sendParticles(ModParticles.POLLEN.get(), getX(), getY(), getZ(), 24, 0.4, 0.4, 0.4, 0.08);
            discard();
        }
    }

    private void search(ServerPlayer owner) {
        goal = Targets.foesAround(owner, position(), HOP_RANGE, 5).stream().filter(foe -> !foe.getUUID().equals(last))
                .min(Comparator.comparingDouble(foe -> foe.distanceToSqr(this))).orElse(null);
        if (goal == null) {
            if (last == null) {
                setPos(position().add(getDeltaMovement()));
            }
            if (tickCount - lostAt > SEARCH_TICKS) {
                ((ServerLevel) level()).sendParticles(ModParticles.POLLEN.get(), getX(), getY(), getZ(), 24, 0.4, 0.4, 0.4, 0.08);
                discard();
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOST, -1);
    }
}
