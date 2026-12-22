package com.illia.bellwardens.entity.expanse;

import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Слід обширу у звичайному світі: спершу купол води, потім дзвін, який можна розбити ззовні. */
public final class ExpanseShellEntity extends Entity {
    public static final int FADE_TICKS = 16;
    public static final int SETTLE_TICKS = 14;

    /** GROWING: купол росте. SETTLED: стиснувся до дзвона. FADING: тане. */
    public enum State { GROWING, SETTLED, FADING }

    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(ExpanseShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ExpanseShellEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STRENGTH =
            SynchedEntityData.defineId(ExpanseShellEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(ExpanseShellEntity.class, EntityDataSerializers.INT);

    private int stateSince;

    public ExpanseShellEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static ExpanseShellEntity create(Level level, Vec3 position, float radius, int color) {
        ExpanseShellEntity shell = new ExpanseShellEntity(ModEntities.EXPANSE_SHELL.get(), level);
        shell.setPos(position);
        shell.entityData.set(RADIUS, radius);
        shell.entityData.set(COLOR, color);
        return shell;
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public void setColor(int color) {
        entityData.set(COLOR, color);
    }

    /** Залишок міцності від 0 до 1. */
    public float strength() {
        return entityData.get(STRENGTH);
    }

    public void setStrength(float value) {
        entityData.set(STRENGTH, value);
    }

    /** Скільки тіків триває поточний стан. */
    public float stateAge(float partialTick) {
        return tickCount - stateSince + partialTick;
    }

    public void settle() {
        setState(State.SETTLED);
    }

    public void fade() {
        setState(State.FADING);
    }

    private void setState(State state) {
        entityData.set(STATE, state.ordinal());
        stateSince = tickCount;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == STATE && level().isClientSide) {
            stateSince = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (state() == State.FADING) {
            if (tickCount - stateSince > FADE_TICKS) {
                discard();
            }
        } else if (ExpanseManager.of(this) == null && tickCount > 1) {
            fade();
        }
    }

    @Override
    public boolean isPickable() {
        return state() == State.SETTLED;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || state() != State.SETTLED || isInvulnerableTo(source)) {
            return false;
        }
        Expanse expanse = ExpanseManager.of(this);
        if (expanse == null) {
            return false;
        }
        expanse.weaken(amount);
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(state() == State.GROWING ? radius() : 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, 0);
        builder.define(RADIUS, 12f);
        builder.define(STRENGTH, 1f);
        builder.define(COLOR, 0xFFFFFF);
    }

    // Обшир не переживає перезапуску, тому записувати нічого.
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
