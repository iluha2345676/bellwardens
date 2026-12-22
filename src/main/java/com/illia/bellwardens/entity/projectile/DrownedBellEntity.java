package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Затонулий дзвін: виринає із землі, б'є через рівні проміжки й тоне назад. */
public final class DrownedBellEntity extends AbilityEntity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> SINKING =
            SynchedEntityData.defineId(DrownedBellEntity.class, EntityDataSerializers.BOOLEAN);

    // Ці числа узгоджені з ключами в drowned_bell.animation.json.
    private static final int RISE_TICKS = 16;
    private static final int TOLL_INTERVAL = 16;
    private static final int SINK_TICKS = 16;
    private static final double RANGE = 20;

    private static final RawAnimation RING = RawAnimation.begin()
            .thenPlay("drowned_bell.rise").thenLoop("drowned_bell.toll");
    private static final RawAnimation SINK = RawAnimation.begin().thenPlayAndHold("drowned_bell.sink");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int tolls;
    private float radius;

    public DrownedBellEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static DrownedBellEntity create(AbilityContext context, int tolls) {
        DrownedBellEntity bell = new DrownedBellEntity(ModEntities.DROWNED_BELL.get(), context.level());
        bell.init(context);
        bell.tolls = tolls;
        bell.radius = context.radius();
        ServerPlayer player = context.player();
        Vec3 point = Targets.aimedGround(player, RANGE);
        bell.moveTo(point.x, point.y, point.z, player.getYRot(), 0);
        context.level().playSound(null, bell.blockPosition(), ModSounds.TIDE_WAVE.get(), SoundSource.PLAYERS, 0.8f, 0.7f);
        return bell;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        int sinceRise = tickCount - RISE_TICKS;
        int end = TOLL_INTERVAL * tolls;
        if (sinceRise > end + SINK_TICKS) {
            discard();
        } else if (sinceRise > end) {
            entityData.set(SINKING, true);
        } else if (sinceRise > 0 && sinceRise % TOLL_INTERVAL == TOLL_INTERVAL / 2) {
            toll(owner);
        } else if (sinceRise < 0) {
            ((ServerLevel) level()).sendParticles(ModParticles.FOAM.get(), getX(), getY() + 0.1, getZ(), 6, 1, 0.1, 1, 0.12);
        }
    }

    private void toll(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        for (LivingEntity target : Targets.enemiesAround(owner, position(), radius, 4)) {
            Targets.hurt(owner, this, target, damage);
            Vec3 away = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            Targets.push(target, target.getDeltaMovement().add(away.scale(0.25)).add(0, 0.12, 0));
        }
        RingOptions.send(level, position(), RingOptions.AMBER, radius);
        RingOptions.send(level, position(), RingOptions.PATINA, radius * 0.6f);
        level.sendParticles(ModParticles.DROPLET.get(), getX(), getY() + 1.5, getZ(), 24, 1.2, 0.8, 1.2, 0.05);
        level.playSound(null, blockPosition(), ModSounds.TIDE_TOLL.get(), SoundSource.PLAYERS, 1.6f, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SINKING, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0,
                state -> state.setAndContinue(entityData.get(SINKING) ? SINK : RING)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
