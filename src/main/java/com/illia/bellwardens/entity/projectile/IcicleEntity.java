package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rime.Frost;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Бурулька, що зірвалася зі стріхи. Там, де розбилася, лишається паморозь. */
public final class IcicleEntity extends AbilityEntity {
    private static final double GRAVITY = 0.09;
    private static final int LIFETIME = 60;

    public IcicleEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    static IcicleEntity create(ServerPlayer owner, Vec3 from, float damage) {
        IcicleEntity icicle = new IcicleEntity(ModEntities.ICICLE.get(), owner.level());
        icicle.setOwner(owner);
        icicle.damage = damage;
        icicle.setPos(from);
        return icicle;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        Vec3 from = position();
        Vec3 next = from.add(getDeltaMovement());
        HitResult hit = level().clip(new ClipContext(from, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        boolean landed = hit.getType() != HitResult.Type.MISS;
        setPos(landed ? hit.getLocation() : next);
        AABB path = new AABB(from, position()).inflate(0.4, 0.1, 0.4);
        LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, path, entity -> Targets.canHurt(owner, entity))
                .stream().findFirst().orElse(null);
        if (target != null) {
            target.invulnerableTime = 0;
            Targets.hurt(owner, this, target, damage);
            Frost.chill(owner, target);
        }
        if (target != null || landed || tickCount > LIFETIME) {
            Frost.draw(owner, target == null ? position() : target.position(), random.nextFloat() * 360);
            ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                    getX(), getY() + 0.2, getZ(), 10, 0.2, 0.2, 0.2, 0.1);
            level().playSound(null, blockPosition(), ModSounds.RIME_ICICLE.get(), SoundSource.PLAYERS, 0.9f, 0.9f + random.nextFloat() * 0.3f);
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
