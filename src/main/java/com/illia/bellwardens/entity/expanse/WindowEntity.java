package com.illia.bellwardens.entity.expanse;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.expanse.ExpanseFixture;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Вікно «Тисячі вікон». Гість може його розбити, і промінь тут обірветься. Згодом скло затягується. */
public final class WindowEntity extends AbilityEntity implements ExpanseFixture {
    private static final EntityDataAccessor<Boolean> BROKEN =
            SynchedEntityData.defineId(WindowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final float STRENGTH = 8;
    private static final int MENDING = 260;

    private float health = STRENGTH;
    private int mendAt;

    public WindowEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static WindowEntity create(ServerPlayer owner, Vec3 position, float yaw) {
        WindowEntity window = new WindowEntity(ModEntities.WINDOW.get(), owner.level());
        window.setOwner(owner);
        window.moveTo(position.x, position.y, position.z, yaw, 0);
        return window;
    }

    public boolean isBroken() {
        return entityData.get(BROKEN);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (isBroken() && tickCount >= mendAt) {
            entityData.set(BROKEN, false);
            health = STRENGTH;
            playSound(ModSounds.GLASS_PANE.get(), 0.7f, 0.8f);
        }
    }

    @Override
    public boolean isPickable() {
        return !isBroken();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isBroken() || !(source.getEntity() instanceof LivingEntity attacker)
                || owner() == null || Targets.isFriend(owner(), attacker)) {
            return false;
        }
        health -= amount;
        if (health > 0) {
            playSound(ModSounds.GLASS_PANE.get(), 1, 1.4f);
            return true;
        }
        entityData.set(BROKEN, true);
        mendAt = tickCount + MENDING;
        ((ServerLevel) level()).sendParticles(ModParticles.SHARD.get(), getX(), getY() + 2.2, getZ(), 70, 0.7, 1.2, 0.7, 0.25);
        level().playSound(null, blockPosition(), ModSounds.GLASS_SHATTER.get(), SoundSource.PLAYERS, 1.4f, 0.8f);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BROKEN, false);
    }
}
