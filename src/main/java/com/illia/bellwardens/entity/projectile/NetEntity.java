package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.knot.Rope;
import com.illia.bellwardens.technique.knot.Tangle;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Невід. У польоті розкручується, а на землі лежить кілька секунд і не випускає тих, кого накрив. */
public final class NetEntity extends AbilityEntity implements Rope {
    private static final EntityDataAccessor<Integer> HOLDER =
            SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SPREAD =
            SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 0.95;
    private static final double GRAVITY = 0.045;
    private static final int MAX_FLIGHT = 60;

    private final Set<UUID> covered = new HashSet<>();
    private int life;
    private int lying;

    public NetEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static NetEntity create(AbilityContext context) {
        NetEntity net = new NetEntity(ModEntities.NET.get(), context.level());
        net.init(context);
        net.life = context.stats().duration();
        ServerPlayer player = context.player();
        net.entityData.set(HOLDER, player.getId());
        net.entityData.set(RADIUS, context.radius());
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(0.8));
        net.moveTo(start.x, start.y, start.z, player.getYRot(), 0);
        net.setDeltaMovement(look.scale(SPEED).add(0, 0.16, 0));
        context.level().playSound(null, player.blockPosition(), ModSounds.KNOT_THROW.get(), SoundSource.PLAYERS, 1, 0.7f);
        return net;
    }

    @Override
    public int holderId() {
        return entityData.get(HOLDER);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public boolean isSpread() {
        return entityData.get(SPREAD);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (isSpread()) {
            hold();
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, from, end,
                getBoundingBox().expandTowards(getDeltaMovement()).inflate(1),
                e -> e instanceof LivingEntity living && Targets.canHurt(owner, living));
        if (entity != null) {
            spread(owner, entity.getEntity().position());
        } else if (block.getType() != HitResult.Type.MISS || tickCount > MAX_FLIGHT) {
            spread(owner, end);
        } else {
            setPos(to);
            setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        }
    }

    private void spread(ServerPlayer owner, Vec3 point) {
        double ground = Targets.surface(level(), point.x, point.y, point.z, 1, 8);
        setPos(point.x, Double.isNaN(ground) ? point.y : ground, point.z);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(SPREAD, true);
        for (LivingEntity target : Targets.enemiesAround(owner, position(), radius(), 3)) {
            Targets.hurt(owner, this, target, damage);
            Tangle.add(target, 2);
            covered.add(target.getUUID());
        }
        ((ServerLevel) level()).sendParticles(ModParticles.THREAD.get(), getX(), getY() + 0.5, getZ(), 24, radius() / 2, 0.3, radius() / 2, 0.05);
        level().playSound(null, blockPosition(), ModSounds.KNOT_SNARE.get(), SoundSource.PLAYERS, 1.1f, 0.7f);
    }

    private void hold() {
        if (++lying > life) {
            discard();
            return;
        }
        for (UUID id : covered) {
            if (((ServerLevel) level()).getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                Vec3 back = position().subtract(target.position()).multiply(1, 0, 1);
                // Під сіткою можна борсатися, але не вийти й не підстрибнути.
                if (back.length() > radius() * 0.7 && back.length() < radius() * 2) {
                    Targets.push(target, back.normalize().scale(0.22).add(0, Math.min(0, target.getDeltaMovement().y), 0));
                }
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(radius() + 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOLDER, -1);
        builder.define(RADIUS, 1f);
        builder.define(SPREAD, false);
    }
}
