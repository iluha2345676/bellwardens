package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rime.Frost;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Кінчик папороті, що росте. Сам він невидимий, а за ним лишаються листки паморозі: стебло й гілки обабіч. */
public final class FernEntity extends AbilityEntity {
    private static final double SPEED = 0.8;
    private static final double LEAF = 1.6;
    private static final double BRANCH = 1.9;
    /** На скільки градусів гілка відхиляється від стебла. */
    private static final float SPLAY = 50;
    private static final double CLIMB = 1.3;

    private final Set<UUID> struck = new HashSet<>();
    private Vec3 way = Vec3.ZERO;
    private double length;
    private double grown;
    private int leaves;

    public FernEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static FernEntity create(AbilityContext context) {
        FernEntity fern = new FernEntity(ModEntities.FERN.get(), context.level());
        fern.init(context);
        fern.length = context.radius();
        ServerPlayer player = context.player();
        fern.way = Vec3.directionFromRotation(0, player.getYRot());
        fern.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        context.level().playSound(null, player.blockPosition(), ModSounds.RIME_FERN.get(), SoundSource.PLAYERS, 1, 1);
        return fern;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        Vec3 next = position().add(way.scale(SPEED));
        double ground = Targets.surface(level(), next.x, next.y, next.z, 1, 4);
        // Вище за сходинку мороз не вилізе.
        if (grown >= length || Double.isNaN(ground) || ground - getY() > CLIMB) {
            discard();
            return;
        }
        setPos(next.x, ground, next.z);
        grown += SPEED;
        if (grown >= leaves * LEAF + 1) {
            leaves++;
            grow(owner, position(), getYRot());
            if (leaves % 2 == 0) {
                for (int side = -1; side <= 1; side += 2) {
                    float yaw = getYRot() + side * SPLAY;
                    grow(owner, position().add(Vec3.directionFromRotation(0, yaw).scale(BRANCH)), yaw);
                }
            }
        }
    }

    private void grow(ServerPlayer owner, Vec3 spot, float yaw) {
        Frost.draw(owner, spot, yaw);
        ((ServerLevel) level()).sendParticles(ModParticles.FLAKE.get(), spot.x, spot.y + 0.3, spot.z, 5, 0.5, 0.2, 0.5, 0.03);
        for (LivingEntity target : Targets.enemiesAround(owner, spot, FrostPatchEntity.RADIUS, 1.8)) {
            if (struck.add(target.getUUID())) {
                Targets.hurt(owner, this, target, damage);
                Frost.chill(owner, target);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
