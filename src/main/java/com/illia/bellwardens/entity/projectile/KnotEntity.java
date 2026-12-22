package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.knot.Rope;
import com.illia.bellwardens.technique.knot.Tangle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Вузол: мотузки від нього йдуть до кожного заплутаного ворога, стягують їх докупи й деякий час не відпускають. */
public final class KnotEntity extends AbilityEntity implements Rope {
    /** За стільки тіків мотузки стягуються, і вузол затягується. */
    public static final int GATHER_TICKS = 10;
    private static final EntityDataAccessor<Integer> HOLDER =
            SynchedEntityData.defineId(KnotEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> BOUND =
            SynchedEntityData.defineId(KnotEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final String IDS = "Ids";
    private static final double SLACK = 1.6;

    private int life;

    public KnotEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static KnotEntity create(AbilityContext context, List<LivingEntity> tangled) {
        KnotEntity knot = new KnotEntity(ModEntities.KNOT.get(), context.level());
        knot.init(context);
        knot.life = context.stats().duration();
        knot.entityData.set(HOLDER, context.player().getId());
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(IDS, tangled.stream().mapToInt(Entity::getId).toArray());
        knot.entityData.set(BOUND, tag);
        Vec3 middle = Vec3.ZERO;
        for (LivingEntity target : tangled) {
            middle = middle.add(target.position().scale(1.0 / tangled.size()));
        }
        knot.setPos(middle.add(0, 0.9, 0));
        return knot;
    }

    @Override
    public int holderId() {
        return entityData.get(HOLDER);
    }

    /** Ті, хто на мотузках і досі живий. */
    public List<LivingEntity> bound() {
        List<LivingEntity> bound = new ArrayList<>();
        for (int id : entityData.get(BOUND).getIntArray(IDS)) {
            if (level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                bound.add(target);
            }
        }
        return bound;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        List<LivingEntity> bound = bound();
        if (tickCount > life || bound.isEmpty()) {
            discard();
            return;
        }
        for (LivingEntity target : bound) {
            Vec3 way = position().subtract(0, 0.9, 0).subtract(target.position());
            if (way.length() > SLACK) {
                double speed = tickCount <= GATHER_TICKS ? 0.38 * way.length() : 0.25;
                Targets.push(target, way.normalize().scale(Math.min(1.5, speed)).add(0, 0.06, 0));
            }
        }
        if (tickCount == GATHER_TICKS) {
            tighten(owner, bound);
        }
    }

    /** Що більше петель на ворогові й що більше сусідів у вузлі, то болючіше. */
    private void tighten(ServerPlayer owner, List<LivingEntity> bound) {
        float crowd = 1 + 0.15f * Math.min(4, bound.size() - 1);
        for (LivingEntity target : bound) {
            int loops = Tangle.release(target);
            target.invulnerableTime = 0;
            Targets.hurt(owner, this, target, damage * crowd * Math.max(1, loops));
        }
        ((ServerLevel) level()).sendParticles(ModParticles.THREAD.get(), getX(), getY(), getZ(), 40, 0.6, 0.6, 0.6, 0.2);
        level().playSound(null, blockPosition(), ModSounds.KNOT_SNARE.get(), SoundSource.PLAYERS, 1.3f, 0.55f);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(18);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOLDER, -1);
        builder.define(BOUND, new CompoundTag());
    }
}
