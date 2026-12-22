package com.illia.bellwardens.entity.boss;

import com.illia.bellwardens.expanse.ExpanseFixture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Один із трьох однакових наметів Ярмарку. Під час гри намети міняються місцями по дузі. */
public final class FairTentEntity extends Entity implements GeoEntity, ExpanseFixture {
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(FairTentEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private FairEntity owner;
    private Vec3 from = Vec3.ZERO;
    private Vec3 goal = Vec3.ZERO;
    private int glide;
    private int glideTotal;
    private boolean outer;

    public FairTentEntity(EntityType<? extends FairTentEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    void place(FairEntity owner, Vec3 place) {
        this.owner = owner;
        goal = place;
    }

    Vec3 goal() {
        return goal;
    }

    void setOpen(boolean open) {
        entityData.set(OPEN, open);
    }

    public boolean isOpen() {
        return entityData.get(OPEN);
    }

    /** Переїжджає на нове місце. Два намети об'їжджають один одного з різних боків. */
    void glideTo(Vec3 place, int ticks, boolean outer) {
        from = position();
        goal = place;
        glide = 0;
        glideTotal = ticks;
        this.outer = outer;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (owner == null || owner.isRemoved()) {
            discard();
            return;
        }
        if (glide < glideTotal) {
            glide++;
            float progress = (float) glide / glideTotal;
            Vec3 way = goal.subtract(from);
            Vec3 bend = new Vec3(-way.z, 0, way.x).normalize().scale(2.4 * Mth.sin(progress * Mth.PI) * (outer ? 1 : -1));
            setPos(from.add(way.scale(progress)).add(bend));
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || owner == null) {
            return false;
        }
        if (source.getEntity() instanceof Player player) {
            owner.guess(this, player);
        }
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OPEN, false);
    }

    // Намет існує лише під час гри, тому записувати нічого.
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation open = RawAnimation.begin().thenPlayAndHold("fair_tent.open");
        RawAnimation closed = RawAnimation.begin().thenLoop("fair_tent.idle");
        controllers.add(new AnimationController<>(this, "main", 4, state -> state.setAndContinue(isOpen() ? open : closed)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
