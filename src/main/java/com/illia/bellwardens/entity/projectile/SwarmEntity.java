package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.hive.Flowers;
import com.illia.bellwardens.technique.hive.Swarm;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Рій навколо пасічника. Одна сутність тримає лічильник бджіл, а самих бджіл малює клієнт. */
public final class SwarmEntity extends AbilityEntity {
    private static final EntityDataAccessor<Integer> KEEPER =
            SynchedEntityData.defineId(SwarmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BEES =
            SynchedEntityData.defineId(SwarmEntity.class, EntityDataSerializers.INT);
    private static final int GROW_TICKS = 70;
    private static final int GROW_BY_FLOWERS = 30;
    private static final int FLOWER_RADIUS = 5;

    private int nextBee = GROW_BY_FLOWERS;

    public SwarmEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static SwarmEntity create(ServerPlayer keeper) {
        SwarmEntity swarm = new SwarmEntity(ModEntities.SWARM.get(), keeper.level());
        swarm.setOwner(keeper);
        swarm.entityData.set(KEEPER, keeper.getId());
        swarm.setPos(keeper.position().add(0, 1, 0));
        return swarm;
    }

    public int keeperId() {
        return entityData.get(KEEPER);
    }

    public Player keeper() {
        return level().getEntity(keeperId()) instanceof Player player ? player : null;
    }

    public int bees() {
        return entityData.get(BEES);
    }

    public void add(int bees) {
        entityData.set(BEES, Mth.clamp(bees() + bees, 0, Swarm.MAX));
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (!owner.isAlive() || owner.isSpectator() || WardenData.get(owner).attunement() != Attunement.HIVE) {
            discard();
            return;
        }
        setPos(owner.position().add(0, 1, 0));
        if (bees() < Swarm.MAX && --nextBee <= 0) {
            add(1);
            boolean flowers = !Flowers.near(level(), owner.blockPosition(), FLOWER_RADIUS, 1).isEmpty();
            nextBee = flowers ? GROW_BY_FLOWERS : GROW_TICKS;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KEEPER, -1);
        builder.define(BEES, 0);
    }
}
