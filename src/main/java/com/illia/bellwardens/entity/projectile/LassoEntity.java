package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.knot.Rope;
import com.illia.bellwardens.technique.knot.Tangle;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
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

/** Аркан. Петля летить від руки, а спійманий ворог тягнеться слідом за вузлярем і б'ється об землю. */
public final class LassoEntity extends AbilityEntity implements Rope {
    private static final EntityDataAccessor<Integer> HOLDER =
            SynchedEntityData.defineId(LassoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAUGHT =
            SynchedEntityData.defineId(LassoEntity.class, EntityDataSerializers.INT);
    private static final double SPEED = 1.3;
    private static final double GRAVITY = 0.03;
    private static final int MAX_FLIGHT = 18;
    private static final double SNAP_DISTANCE = 22;
    private static final int DRAG_INTERVAL = 10;

    private float length;
    private int holdTicks;
    private int heldTicks;

    public LassoEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static LassoEntity create(AbilityContext context) {
        LassoEntity lasso = new LassoEntity(ModEntities.LASSO.get(), context.level());
        lasso.init(context);
        lasso.length = context.stats().radius();
        lasso.holdTicks = Math.round(context.stats().duration() * context.power());
        ServerPlayer player = context.player();
        lasso.entityData.set(HOLDER, player.getId());
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(0.6)).add(0, -0.2, 0);
        lasso.moveTo(start.x, start.y, start.z, player.getYRot(), 0);
        lasso.setDeltaMovement(look.scale(SPEED));
        context.level().playSound(null, player.blockPosition(), ModSounds.KNOT_THROW.get(), SoundSource.PLAYERS, 1, 1);
        return lasso;
    }

    @Override
    public int holderId() {
        return entityData.get(HOLDER);
    }

    public Entity holder() {
        return level().getEntity(holderId());
    }

    /** Спійманий ворог або null, поки петля летить. */
    public LivingEntity caught() {
        return level().getEntity(entityData.get(CAUGHT)) instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (entityData.get(CAUGHT) >= 0) {
            drag(owner);
        } else {
            fly(owner);
        }
    }

    private void fly(ServerPlayer owner) {
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, from, end,
                getBoundingBox().expandTowards(getDeltaMovement()).inflate(1),
                e -> e instanceof LivingEntity living && Targets.canHurt(owner, living));
        if (entity != null) {
            LivingEntity target = (LivingEntity) entity.getEntity();
            Targets.hurt(owner, this, target, damage);
            Tangle.add(target, 1);
            entityData.set(CAUGHT, target.getId());
            setDeltaMovement(Vec3.ZERO);
            setPos(target.position());
            level().playSound(null, blockPosition(), ModSounds.KNOT_SNARE.get(), SoundSource.PLAYERS, 1, 1);
        } else if (block.getType() != HitResult.Type.MISS || tickCount > MAX_FLIGHT) {
            discard();
        } else {
            setPos(to);
            setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        }
    }

    private void drag(ServerPlayer owner) {
        LivingEntity target = caught();
        if (++heldTicks > holdTicks || target == null || !target.isAlive() || target.distanceTo(owner) > SNAP_DISTANCE) {
            discard();
            return;
        }
        setPos(target.position());
        Vec3 way = owner.position().subtract(target.position());
        double excess = way.length() - length;
        if (excess <= 0) {
            return;
        }
        Vec3 pull = way.normalize().scale(Math.min(0.75, 0.1 + excess * 0.16));
        Targets.push(target, target.getDeltaMovement().scale(0.35).add(pull));
        // Боляче лише тоді, коли тягнуть по-справжньому, а не ледь натягують мотузку.
        if (excess > 1 && heldTicks % DRAG_INTERVAL == 0) {
            Targets.hurt(owner, this, target, damage * 0.4f);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(SNAP_DISTANCE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOLDER, -1);
        builder.define(CAUGHT, -1);
    }
}
