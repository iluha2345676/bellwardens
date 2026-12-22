package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.technique.post.Stamps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Марка над головою адресата. Той, хто її поставив, бачить її навіть крізь стіни. */
public final class StampEntity extends AbilityEntity {
    private static final EntityDataAccessor<Integer> SENDER =
            SynchedEntityData.defineId(StampEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET =
            SynchedEntityData.defineId(StampEntity.class, EntityDataSerializers.INT);

    public StampEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static StampEntity create(ServerPlayer owner, LivingEntity target) {
        StampEntity stamp = new StampEntity(ModEntities.STAMP.get(), target.level());
        stamp.setOwner(owner);
        stamp.entityData.set(SENDER, owner.getId());
        stamp.entityData.set(TARGET, target.getId());
        stamp.setPos(target.position());
        return stamp;
    }

    public int senderId() {
        return entityData.get(SENDER);
    }

    /** Адресат або null. */
    public LivingEntity target() {
        return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        LivingEntity target = target();
        if (target == null || !target.isAlive() || !Stamps.isStamped(target)) {
            discard();
        } else {
            setPos(target.position());
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SENDER, -1);
        builder.define(TARGET, -1);
    }
}
