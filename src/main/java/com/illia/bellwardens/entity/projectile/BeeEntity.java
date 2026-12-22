package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.hive.Swarm;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Бджола зі світла. Одні жалять і зникають, інші торкаються ворога чи квітки й несуть додому мед. */
public final class BeeEntity extends AbilityEntity {
    private static final EntityDataAccessor<Boolean> LADEN =
            SynchedEntityData.defineId(BeeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 0.6;
    private static final double TURN = 0.18;
    private static final int LIFETIME = 120;
    private static final float HONEY_HEAL = 1.5f;
    private static final float HONEY_ENERGY = 4;

    private LivingEntity target;
    private Vec3 flower;
    private boolean harvester;

    public BeeEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    private static BeeEntity create(ServerPlayer owner, Vec3 start, Vec3 way, float damage) {
        BeeEntity bee = new BeeEntity(ModEntities.BEE.get(), owner.level());
        bee.setOwner(owner);
        bee.damage = damage;
        bee.setPos(start);
        bee.setDeltaMovement(way.normalize().scale(SPEED));
        return bee;
    }

    /** Жалить. Ціль може бути null: тоді бджола шукає її сама. */
    public static BeeEntity sting(ServerPlayer owner, Vec3 start, Vec3 way, LivingEntity target, float damage) {
        BeeEntity bee = create(owner, start, way, damage);
        bee.target = target;
        return bee;
    }

    /** Збирає мед з ворога або з квітки. Без них повертається з порожніми лапками. */
    public static BeeEntity harvest(ServerPlayer owner, Vec3 start, Vec3 way, LivingEntity foe, Vec3 flower, float damage) {
        BeeEntity bee = create(owner, start, way, damage);
        bee.harvester = true;
        bee.target = foe;
        bee.flower = flower;
        return bee;
    }

    /** Вороги, на яких дивиться пасічник: спершу ті, що ближче до прицілу. */
    public static List<LivingEntity> inSight(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        ToDoubleFunction<LivingEntity> aim = foe -> -foe.getEyePosition().subtract(eye).normalize().dot(look);
        return Targets.enemiesAround(player, player.position(), range, range).stream()
                .filter(foe -> aim.applyAsDouble(foe) < -0.8).sorted(Comparator.comparingDouble(aim)).toList();
    }

    /** Чи несе бджола мед. */
    public boolean isLaden() {
        return entityData.get(LADEN);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > LIFETIME) {
            vanish();
        } else if (harvester) {
            gather(owner);
        } else {
            attack(owner);
        }
    }

    private void attack(ServerPlayer owner) {
        if (target == null || !Targets.canHurt(owner, target)) {
            target = Targets.foesAround(owner, position(), 8, 6).stream()
                    .min(Comparator.comparingDouble(foe -> foe.distanceToSqr(this))).orElse(null);
        }
        Vec3 goal = target == null ? position().add(getDeltaMovement().scale(4)) : body(target);
        fly(goal);
        if (target == null && tickCount > 30) {
            // Ворогів немає, тож бджола ціла повертається в рій.
            harvester = true;
        } else if (target != null && reached(goal, target)) {
            target.invulnerableTime = 0;
            Targets.hurt(owner, this, target, damage);
            level().playSound(null, blockPosition(), ModSounds.HIVE_STING.get(), SoundSource.PLAYERS, 0.7f, 0.9f + random.nextFloat() * 0.3f);
            vanish();
        }
    }

    private void gather(ServerPlayer owner) {
        if (target != null && Targets.canHurt(owner, target)) {
            Vec3 goal = body(target);
            fly(goal);
            if (reached(goal, target)) {
                target.invulnerableTime = 0;
                Targets.hurt(owner, this, target, damage);
                load();
            }
        } else if (flower != null) {
            fly(flower);
            if (position().distanceTo(flower) < 0.7) {
                load();
            }
        } else {
            Vec3 home = owner.position().add(0, 1.2, 0);
            fly(home);
            if (tickCount > 10 && position().distanceTo(home) < 1) {
                deliver(owner);
            }
        }
    }

    private void load() {
        target = null;
        flower = null;
        entityData.set(LADEN, true);
        ((ServerLevel) level()).sendParticles(ModParticles.POLLEN.get(), getX(), getY(), getZ(), 6, 0.15, 0.15, 0.15, 0.03);
    }

    private void deliver(ServerPlayer owner) {
        if (isLaden()) {
            owner.heal(HONEY_HEAL);
            WardenData data = WardenData.get(owner);
            data.setEnergy(data.energy() + HONEY_ENERGY);
            level().playSound(null, blockPosition(), ModSounds.HIVE_HONEY.get(), SoundSource.PLAYERS, 0.7f, 0.9f + random.nextFloat() * 0.3f);
        }
        Swarm.welcome(owner);
        discard();
    }

    /** Що довше бджола в дорозі, то крутіше повертає, і завжди трохи петляє. */
    private void fly(Vec3 goal) {
        Vec3 way = goal.subtract(position());
        Vec3 wobble = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(0.06);
        double turn = Math.min(0.7, TURN + tickCount * 0.012);
        setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(Math.min(SPEED, way.length())), turn).add(wobble));
        setPos(position().add(getDeltaMovement()));
        setYRot((float) Math.toDegrees(-Mth.atan2(getDeltaMovement().x, getDeltaMovement().z)));
    }

    private static Vec3 body(LivingEntity target) {
        return target.position().add(0, target.getBbHeight() * 0.65, 0);
    }

    private boolean reached(Vec3 goal, LivingEntity target) {
        return position().distanceTo(goal) < 0.7 + target.getBbWidth() / 2;
    }

    private void vanish() {
        ((ServerLevel) level()).sendParticles(ModParticles.POLLEN.get(), getX(), getY(), getZ(), 5, 0.1, 0.1, 0.1, 0.04);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LADEN, false);
    }
}
