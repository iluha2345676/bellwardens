package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Засніжена стріха в повітрі. Бурулька зривається над ворогом, щойно той опиниться під дахом, а решта падає наприкінці. */
public final class EavesEntity extends AbilityEntity {
    public static final int ICICLES = 9;
    public static final float HALF_LENGTH = 3.6f;
    public static final float HALF_DEPTH = 1.5f;
    public static final int GROW_TICKS = 8;
    private static final double HEIGHT = 5.5;
    private static final double LOWEST = 2.6;
    private static final int DROP_INTERVAL = 5;
    private static final EntityDataAccessor<Integer> HANGING = SynchedEntityData.defineId(EavesEntity.class, EntityDataSerializers.INT);

    private int life;

    public EavesEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static EavesEntity create(AbilityContext context) {
        EavesEntity eaves = new EavesEntity(ModEntities.EAVES.get(), context.level());
        eaves.init(context);
        eaves.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 spot = Targets.aimedGround(player, context.stats().radius());
        // У низькій печері стріха чіпляється під саму стелю.
        HitResult roof = context.level().clip(new ClipContext(spot.add(0, 1, 0), spot.add(0, HEIGHT + 0.8, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double height = roof.getType() == HitResult.Type.MISS ? HEIGHT : Math.max(LOWEST, roof.getLocation().y - spot.y - 0.8);
        eaves.moveTo(spot.x, spot.y + height, spot.z, player.getYRot(), 0);
        context.level().playSound(null, eaves.blockPosition(), ModSounds.RIME_EAVES.get(), SoundSource.PLAYERS, 1, 1);
        return eaves;
    }

    public boolean isHanging(int icicle) {
        return (entityData.get(HANGING) & 1 << icicle) != 0;
    }

    /** Де висить бурулька вздовж даху. */
    public static float along(int icicle) {
        return HALF_LENGTH * (2f * (icicle + 0.5f) / ICICLES - 1);
    }

    /** Бурульки висять у два ряди врозбіг. */
    public static float across(int icicle) {
        return icicle % 2 == 0 ? -0.7f : 0.7f;
    }

    private Vec3 side() {
        return Vec3.directionFromRotation(0, getYRot() - 90);
    }

    private Vec3 front() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount >= life || entityData.get(HANGING) == 0) {
            for (int i = 0; i < ICICLES; i++) {
                if (isHanging(i)) {
                    drop(owner, i, position().add(side().scale(along(i))).add(front().scale(across(i))));
                }
            }
            ((ServerLevel) level()).sendParticles(ModParticles.FLAKE.get(), getX(), getY(), getZ(), 40, 2, 0.3, 2, 0.05);
            discard();
            return;
        }
        if (tickCount < GROW_TICKS || tickCount % DROP_INTERVAL != 0) {
            return;
        }
        for (LivingEntity target : Targets.enemiesAround(owner, position().add(0, -4, 0), HALF_LENGTH + 1.5, 4.5)) {
            Vec3 offset = target.position().subtract(position());
            double u = offset.dot(side());
            if (Math.abs(u) < HALF_LENGTH + 0.4 && Math.abs(offset.dot(front())) < HALF_DEPTH + 0.4 && dropNearest(owner, target, u)) {
                return;
            }
        }
    }

    private boolean dropNearest(ServerPlayer owner, LivingEntity target, double u) {
        int nearest = -1;
        for (int i = 0; i < ICICLES; i++) {
            if (isHanging(i) && (nearest < 0 || Math.abs(along(i) - u) < Math.abs(along(nearest) - u))) {
                nearest = i;
            }
        }
        // Бурулька падає рівно вниз, тож далека вже не дістане.
        if (nearest < 0 || Math.abs(along(nearest) - u) > 1.6) {
            return false;
        }
        drop(owner, nearest, new Vec3(target.getX(), getY(), target.getZ()));
        return true;
    }

    private void drop(ServerPlayer owner, int icicle, Vec3 from) {
        entityData.set(HANGING, entityData.get(HANGING) & ~(1 << icicle));
        level().addFreshEntity(IcicleEntity.create(owner, from, damage));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HANGING, (1 << ICICLES) - 1);
    }
}
