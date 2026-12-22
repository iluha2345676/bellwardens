package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clay.ClayWork;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Грудка сирої глини. Розляпується об першу перешкоду й налипає на ворогів поруч. */
public final class ClayLumpEntity extends AbilityEntity {
    private static final double SPEED = 1.1;
    private static final double GRAVITY = 0.05;
    private static final int MAX_FLIGHT = 60;

    private float radius;

    public ClayLumpEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static ClayLumpEntity create(AbilityContext context) {
        ClayLumpEntity lump = new ClayLumpEntity(ModEntities.CLAY_LUMP.get(), context.level());
        lump.init(context);
        lump.radius = context.radius();
        ServerPlayer player = context.player();
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(0.6)).add(0, -0.3, 0);
        lump.moveTo(start.x, start.y, start.z, player.getYRot(), 0);
        lump.setDeltaMovement(look.scale(SPEED).add(0, 0.12, 0));
        context.level().playSound(null, player.blockPosition(), ModSounds.CLAY_KNEAD.get(), SoundSource.PLAYERS, 0.8f, 1.4f);
        return lump;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, from, end,
                getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.8),
                e -> e instanceof LivingEntity living && Targets.canHurt(owner, living));
        if (entity != null) {
            LivingEntity target = (LivingEntity) entity.getEntity();
            Targets.hurt(owner, this, target, damage);
            ClayWork.smear(target, 1);
            splat(owner, target.position().add(0, 0.6, 0));
        } else if (block.getType() != HitResult.Type.MISS || tickCount > MAX_FLIGHT) {
            splat(owner, end);
        } else {
            setPos(to);
            setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        }
    }

    private void splat(ServerPlayer owner, Vec3 center) {
        ClayWork.splatter(owner, (ServerLevel) level(), center, radius);
        discard();
    }

    @Override
    protected void clientTick() {
        level().addParticle(ModParticles.CLAY.get(), getX(), getY() + 0.2, getZ(), 0, 0, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
