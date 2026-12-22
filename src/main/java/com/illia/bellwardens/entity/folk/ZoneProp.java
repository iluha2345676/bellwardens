package com.illia.bellwardens.entity.folk;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Нерухома річ у тихій зоні: її не зрушити й не зламати, лише торкнутися. */
public abstract class ZoneProp extends Entity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected ZoneProp(EntityType<?> type, Level level) {
        super(type, level);
    }

    public abstract void touch(ServerPlayer player);

    @Override
    public final InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            touch(server);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Земля під річчю може зникнути: тоді вона опускається. */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (tickCount % 20 == 0 || !onGround())) {
            setDeltaMovement(0, onGround() ? -0.04 : Math.max(-0.8, getDeltaMovement().y - 0.04), 0);
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
