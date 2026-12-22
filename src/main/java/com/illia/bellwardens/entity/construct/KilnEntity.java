package com.illia.bellwardens.entity.construct;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clay.ClayCoatAbility;
import com.illia.bellwardens.technique.clay.ClayWork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Гончарна піч. Кожен її подих пече ворогів, обпалює глину й гартує вироби господаря. */
public final class KilnEntity extends AbilityEntity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> SINKING =
            SynchedEntityData.defineId(KilnEntity.class, EntityDataSerializers.BOOLEAN);
    // Ці числа узгоджені з ключами в kiln.animation.json.
    private static final int RISE_TICKS = 14;
    private static final int BREATH_INTERVAL = 20;
    private static final int SINK_TICKS = 14;
    private static final double RANGE = 14;
    private static final int EMBER = 0xF08A3C;

    private static final RawAnimation BURN = RawAnimation.begin().thenPlay("kiln.rise").thenLoop("kiln.breathe");
    private static final RawAnimation SINK = RawAnimation.begin().thenPlayAndHold("kiln.sink");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float radius;
    private int life;

    public KilnEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static KilnEntity create(AbilityContext context) {
        KilnEntity kiln = new KilnEntity(ModEntities.KILN.get(), context.level());
        kiln.init(context);
        kiln.radius = context.radius();
        kiln.life = context.stats().duration();
        ServerPlayer player = context.player();
        // Устя печі дивиться на гончаря.
        kiln.setPos(Targets.aimedGround(player, RANGE));
        kiln.setYRot(player.getYRot() + 180);
        context.level().playSound(null, kiln.blockPosition(), ModSounds.CLAY_KILN.get(), SoundSource.PLAYERS, 1.2f, 1);
        return kiln;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        int burning = tickCount - RISE_TICKS;
        if (burning > life + SINK_TICKS) {
            discard();
        } else if (burning > life) {
            entityData.set(SINKING, true);
        } else if (burning > 0 && burning % BREATH_INTERVAL == BREATH_INTERVAL / 2) {
            breathe(owner);
        }
    }

    private void breathe(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        for (LivingEntity target : Targets.enemiesAround(owner, position(), radius, 3)) {
            // Готову шкаралупу жар не розбиває: вона чекає на удар.
            if (!ClayWork.bake(owner, target) && !target.hasEffect(ModEffects.BAKED)) {
                Targets.hurt(owner, this, target, damage);
                target.igniteForSeconds(1);
            }
        }
        for (MakitraEntity makitra : level.getEntitiesOfClass(MakitraEntity.class, getBoundingBox().inflate(radius))) {
            if (makitra.isOwnedBy(owner)) {
                makitra.fire();
            }
        }
        if (owner.distanceToSqr(this) <= radius * radius) {
            ClayCoatAbility.harden(owner);
        }
        RingOptions.send(level, position().add(0, 0.1, 0), EMBER, radius);
        level.sendParticles(ModParticles.EMBER.get(), getX(), getY() + 1, getZ(), 24, 0.9, 0.5, 0.9, 0.08);
    }

    @Override
    protected void clientTick() {
        if (!entityData.get(SINKING) && tickCount > RISE_TICKS && tickCount % 3 == 0) {
            level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 2.6, getZ(), 0, 0.05, 0);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SINKING, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0,
                state -> state.setAndContinue(entityData.get(SINKING) ? SINK : BURN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
