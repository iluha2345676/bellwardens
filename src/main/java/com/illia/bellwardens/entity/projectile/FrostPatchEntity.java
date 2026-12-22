package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.technique.rime.Frost;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Листок морозного візерунка на землі. Студить ворогів, а від Криголама стає льодяними шпилями. */
public final class FrostPatchEntity extends AbilityEntity {
    public static final float RADIUS = 1.5f;
    public static final int LIFETIME = 400;
    /** Стільки тіків шпилі стоять над землею. */
    public static final int SPIKE_TICKS = 16;
    private static final int CHILL_INTERVAL = 20;
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(FrostPatchEntity.class, EntityDataSerializers.INT);
    /** Вік, у якому листок зникне. */
    private static final EntityDataAccessor<Integer> END = SynchedEntityData.defineId(FrostPatchEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHATTERED = SynchedEntityData.defineId(FrostPatchEntity.class, EntityDataSerializers.BOOLEAN);

    public FrostPatchEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static FrostPatchEntity create(ServerPlayer owner, Vec3 spot, float yaw) {
        FrostPatchEntity patch = new FrostPatchEntity(ModEntities.FROST_PATCH.get(), owner.level());
        patch.setOwner(owner);
        patch.entityData.set(OWNER, owner.getId());
        patch.moveTo(spot.x, spot.y, spot.z, yaw, 0);
        return patch;
    }

    public boolean belongsTo(Player player) {
        return entityData.get(OWNER) == player.getId();
    }

    public boolean isShattered() {
        return entityData.get(SHATTERED);
    }

    /** Скільки тіків листкові лишилося. */
    public int ticksLeft() {
        return entityData.get(END) - tickCount;
    }

    public void refresh() {
        entityData.set(END, tickCount + LIFETIME);
    }

    public void shatter() {
        entityData.set(SHATTERED, true);
        entityData.set(END, tickCount + SPIKE_TICKS);
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                getX(), getY() + 0.5, getZ(), 12, 0.5, 0.4, 0.5, 0.1);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (ticksLeft() <= 0) {
            discard();
        } else if (!isShattered() && (tickCount + getId()) % CHILL_INTERVAL == 0) {
            for (LivingEntity target : Targets.enemiesAround(owner, position(), RADIUS, 1)) {
                Frost.chill(owner, target);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(END, LIFETIME);
        builder.define(SHATTERED, false);
    }
}
