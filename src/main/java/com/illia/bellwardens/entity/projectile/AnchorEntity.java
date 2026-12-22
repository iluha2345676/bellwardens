package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Якір на ланцюзі. У польоті ланцюг тягнеться до власника, після влучання тримає ворога. */
public final class AnchorEntity extends AbilityEntity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> STUCK =
            SynchedEntityData.defineId(AnchorEntity.class, EntityDataSerializers.BOOLEAN);
    /** На що вказує ланцюг: у польоті власник, потім спійманий ворог. */
    private static final EntityDataAccessor<Integer> CHAINED =
            SynchedEntityData.defineId(AnchorEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("anchor.fly");
    private static final RawAnimation SETTLE = RawAnimation.begin().thenPlayAndHold("anchor.settle");
    private static final double SPEED = 1.5;
    private static final double GRAVITY = 0.04;
    private static final int MAX_FLIGHT = 40;
    private static final double SNAG_RADIUS = 2.5;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float chainLength;
    private int holdTicks;
    private int stuckTicks;

    public AnchorEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static AnchorEntity create(AbilityContext context) {
        AnchorEntity anchor = new AnchorEntity(ModEntities.ANCHOR.get(), context.level());
        anchor.init(context);
        anchor.chainLength = context.stats().radius();
        anchor.holdTicks = Math.round(context.stats().duration() * context.power());
        ServerPlayer player = context.player();
        anchor.entityData.set(CHAINED, player.getId());
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(0.6)).add(0, -0.3, 0);
        anchor.moveTo(start.x, start.y, start.z, player.getYRot(), 0);
        anchor.setDeltaMovement(look.scale(SPEED));
        context.level().playSound(null, player.blockPosition(), ModSounds.TIDE_ANCHOR.get(), SoundSource.PLAYERS, 1, 1.1f);
        return anchor;
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    public Entity chained() {
        return level().getEntity(entityData.get(CHAINED));
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (isStuck()) {
            hold();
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
            stick(owner, target.position(), target);
        } else if (block.getType() != HitResult.Type.MISS) {
            LivingEntity nearest = Targets.enemiesAround(owner, end, SNAG_RADIUS, 2).stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(end))).orElse(null);
            stick(owner, end, nearest);
        } else if (tickCount > MAX_FLIGHT) {
            discard();
        } else {
            setPos(to);
            setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        }
    }

    private void stick(ServerPlayer owner, Vec3 point, LivingEntity target) {
        double ground = Targets.surface(level(), point.x, point.y, point.z, 0, 6);
        setPos(point.x, Double.isNaN(ground) ? point.y : ground, point.z);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(STUCK, true);
        entityData.set(CHAINED, target == null ? -1 : target.getId());
        if (target == null) {
            holdTicks = 20;
        } else {
            Targets.hurt(owner, this, target, damage);
        }
        RingOptions.send((ServerLevel) level(), position(), RingOptions.PATINA, chainLength);
        level().playSound(null, blockPosition(), ModSounds.TIDE_ANCHOR.get(), SoundSource.PLAYERS, 1, 0.7f);
    }

    private void hold() {
        Entity target = chained();
        boolean lost = entityData.get(CHAINED) != -1 && (target == null || !target.isAlive()
                || target.distanceToSqr(this) > 32 * 32);
        if (++stuckTicks > holdTicks || lost) {
            discard();
            return;
        }
        if (target instanceof LivingEntity living) {
            Vec3 back = position().subtract(living.position());
            double excess = back.length() - chainLength;
            if (excess > 0) {
                // Натягнутий ланцюг гасить рух назовні й підтягує тим сильніше, чим далі ціль.
                Vec3 pull = back.normalize().scale(Math.min(0.6, 0.12 + excess * 0.25));
                Targets.push(living, living.getDeltaMovement().scale(0.4).add(pull));
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STUCK, false);
        builder.define(CHAINED, -1);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(isStuck() ? SETTLE : FLY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
