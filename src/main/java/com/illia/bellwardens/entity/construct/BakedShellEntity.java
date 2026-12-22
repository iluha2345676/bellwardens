package com.illia.bellwardens.entity.construct;

import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Видима череп'яна шкаралупа на ворогові. Гра не розповідає сусідам про ефекти істот, тому вигляд тримає окрема сутність. */
public final class BakedShellEntity extends AbilityEntity {
    private static final EntityDataAccessor<Integer> TARGET =
            SynchedEntityData.defineId(BakedShellEntity.class, EntityDataSerializers.INT);

    public BakedShellEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static BakedShellEntity create(ServerPlayer owner, LivingEntity target) {
        BakedShellEntity shell = new BakedShellEntity(ModEntities.BAKED_SHELL.get(), target.level());
        shell.setOwner(owner);
        shell.entityData.set(TARGET, target.getId());
        shell.setPos(target.position());
        return shell;
    }

    /** Той, хто всередині, або null. */
    public LivingEntity target() {
        return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        LivingEntity target = target();
        if (target == null || !target.isAlive() || !target.hasEffect(ModEffects.BAKED)) {
            discard();
        } else {
            setPos(target.position());
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TARGET, -1);
    }
}
