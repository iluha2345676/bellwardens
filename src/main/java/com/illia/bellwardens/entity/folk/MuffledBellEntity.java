package com.illia.bellwardens.entity.folk;

import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.zone.QuietZones;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/** Дзвін, обмотаний вовною. Чотири шари знімають дотиками, і кожен порух чути. Розмотаний дзвін відсуває тишу. */
public final class MuffledBellEntity extends ZoneProp {
    public static final int LAYERS = 4;
    private static final int PAUSE = 7;
    private static final EntityDataAccessor<Integer> WOOL = SynchedEntityData.defineId(MuffledBellEntity.class, EntityDataSerializers.INT);
    private int touchedAt = -PAUSE;

    public MuffledBellEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** Скільки шарів вовни лишилося. */
    public int wool() {
        return entityData.get(WOOL);
    }

    @Override
    public void touch(ServerPlayer player) {
        if (wool() > 0 && tickCount - touchedAt >= PAUSE) {
            touchedAt = tickCount;
            unwrap(player);
        }
    }

    /** Знімає один шар. */
    public void unwrap(ServerPlayer player) {
        int left = wool() - 1;
        entityData.set(WOOL, left);
        ((ServerLevel) level()).sendParticles(ModParticles.LINT.get(), getX(), getY() + 1.1, getZ(), 10, 0.35, 0.3, 0.35, 0.04);
        if (left > 0) {
            triggerAnim("main", "tug");
            level().playSound(null, blockPosition(), ModSounds.ZONE_UNWRAP.get(), SoundSource.BLOCKS, 1, 0.8f + 0.12f * (LAYERS - left));
            QuietZones.noise(player, 9);
        } else {
            level().playSound(null, blockPosition(), ModSounds.ZONE_FREE.get(), SoundSource.BLOCKS, 2.5f, 1);
            QuietZones.freed(player, this);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WOOL, LAYERS);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(WOOL, tag.contains("Wool") ? tag.getInt("Wool") : LAYERS);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Wool", wool());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation still = RawAnimation.begin().thenLoop("muffled_bell.idle");
        RawAnimation ring = RawAnimation.begin().thenLoop("muffled_bell.ring");
        controllers.add(new AnimationController<>(this, "main", 2, state -> state.setAndContinue(wool() > 0 ? still : ring))
                .triggerableAnim("tug", RawAnimation.begin().thenPlay("muffled_bell.tug")));
    }
}
