package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.post.Stamps;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Бандероль. Лежить і важчає, а тоді розривається: сама або коли поруч опиниться ворог. */
public final class ParcelEntity extends AbilityEntity {
    /** За стільки тіків пакунок набирає повної ваги. */
    public static final int FULL_WEIGHT = 80;
    private static final EntityDataAccessor<Integer> LANDED =
            SynchedEntityData.defineId(ParcelEntity.class, EntityDataSerializers.INT);
    private static final double SPEED = 0.8;
    private static final double GRAVITY = 0.06;
    private static final int FUSE = 12;
    private static final double TOUCH = 1.6;

    private float radius;
    private int life;

    public ParcelEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static ParcelEntity create(AbilityContext context) {
        ParcelEntity parcel = new ParcelEntity(ModEntities.PARCEL.get(), context.level());
        parcel.init(context);
        parcel.radius = context.radius();
        parcel.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(0.7)).add(0, -0.2, 0);
        parcel.moveTo(start.x, start.y, start.z, player.getYRot(), 0);
        parcel.setDeltaMovement(look.scale(SPEED).add(0, 0.18, 0));
        context.level().playSound(null, player.blockPosition(), ModSounds.POST_PARCEL.get(), SoundSource.PLAYERS, 1, 1);
        return parcel;
    }

    /** Вага від 0 до 1. У польоті пакунок ще легкий. */
    public float weight(float partialTick) {
        int landed = entityData.get(LANDED);
        return landed < 0 ? 0 : Mth.clamp((tickCount - landed + partialTick) / FULL_WEIGHT, 0, 1);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        int landed = entityData.get(LANDED);
        if (landed < 0) {
            fly();
            return;
        }
        int lying = tickCount - landed;
        if (lying > life || lying > FUSE && !Targets.enemiesAround(owner, position(), TOUCH, 1.6).isEmpty()) {
            open(owner);
        }
    }

    private void fly() {
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() == HitResult.Type.MISS && tickCount < 60) {
            setPos(to);
            setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        } else if (block.getType() != HitResult.Type.MISS && block.getDirection() != Direction.UP) {
            // Від стіни чи стелі пакунок відскакує й падає.
            setPos(block.getLocation().add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.3)));
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        } else {
            setPos(block.getLocation());
            setDeltaMovement(Vec3.ZERO);
            entityData.set(LANDED, tickCount);
            level().playSound(null, blockPosition(), ModSounds.POST_PARCEL.get(), SoundSource.PLAYERS, 1, 0.7f);
        }
    }

    private void open(ServerPlayer owner) {
        float power = 1 + weight(0);
        for (LivingEntity target : Targets.enemiesAround(owner, position(), radius, 3)) {
            Targets.hurt(owner, this, target, damage * power);
            Stamps.mark(owner, target);
            Targets.push(target, target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.35 * power).add(0, 0.25, 0));
        }
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(ModParticles.PAPER.get(), getX(), getY() + 0.5, getZ(), 50, 0.4, 0.4, 0.4, 0.3);
        RingOptions.send(level, position(), 0x86A4D6, radius);
        level.playSound(null, blockPosition(), ModSounds.POST_BURST.get(), SoundSource.PLAYERS, 1.2f, 1.2f - 0.3f * weight(0));
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LANDED, -1);
    }
}
