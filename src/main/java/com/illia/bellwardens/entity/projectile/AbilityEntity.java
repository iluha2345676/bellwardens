package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Основа для сутностей здібностей: пам'ятає власника, шкоду й зникає, коли власника немає поруч. */
public abstract class AbilityEntity extends Entity {
    private UUID ownerId;
    protected float damage;

    protected AbilityEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    protected void setOwner(ServerPlayer player) {
        ownerId = player.getUUID();
    }

    protected void init(AbilityContext context) {
        setOwner(context.player());
        damage = context.damage();
    }

    protected ServerPlayer owner() {
        return ownerId != null && level().getPlayerByUUID(ownerId) instanceof ServerPlayer player ? player : null;
    }

    public final boolean isOwnedBy(ServerPlayer player) {
        return player.getUUID().equals(ownerId);
    }

    @Override
    public final void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null) {
            discard();
        } else {
            serverTick(owner);
        }
    }

    protected abstract void serverTick(ServerPlayer owner);

    protected void clientTick() {}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    // Сутності здібностей не зберігаються (noSave), тому записувати нічого.
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
