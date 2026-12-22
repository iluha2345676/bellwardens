package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.expanse.LightRayEntity;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.knot.Rope;
import com.illia.bellwardens.technique.knot.Tangle;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Линва-перечіпка. Хто через неї біжить, падає й заплутується. Після чотирьох падінь линва рветься. */
public final class TripLineEntity extends AbilityEntity implements Rope {
    private static final EntityDataAccessor<Integer> HOLDER =
            SynchedEntityData.defineId(TripLineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> SPAN =
            SynchedEntityData.defineId(TripLineEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> PLUCKED =
            SynchedEntityData.defineId(TripLineEntity.class, EntityDataSerializers.INT);
    private static final int STRENGTH = 4;
    private static final int REST = 40;
    private static final int STAGGER_TICKS = 25;
    private static final double MIN_LENGTH = 4;

    private final Map<UUID, Integer> tripped = new HashMap<>();
    private int life;
    private int falls;
    /** Лише для клієнта: коли линву зачепили востаннє. */
    public int shownPlucks;
    public int pluckedAt;

    public TripLineEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static TripLineEntity create(AbilityContext context) {
        TripLineEntity line = new TripLineEntity(ModEntities.TRIP_LINE.get(), context.level());
        line.init(context);
        line.life = Math.round(context.stats().duration() * context.power());
        ServerPlayer player = context.player();
        Vec3 from = player.position();
        Vec3 to = Targets.aimedGround(player, context.stats().radius());
        if (to.distanceTo(from) < MIN_LENGTH) {
            // Дивитися собі під ноги замало: линва лягає впоперек перед гравцем.
            Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x).scale(context.stats().radius() / 4);
            to = from.add(ahead.scale(2)).add(side);
            from = from.add(ahead.scale(2)).subtract(side);
        }
        line.entityData.set(HOLDER, player.getId());
        line.entityData.set(SPAN, to.subtract(from).toVector3f());
        line.setPos(from);
        context.level().playSound(null, player.blockPosition(), ModSounds.KNOT_STRETCH.get(), SoundSource.PLAYERS, 1, 1);
        return line;
    }

    @Override
    public int holderId() {
        return entityData.get(HOLDER);
    }

    /** Другий кінець линви відносно першого. */
    public Vec3 span() {
        return new Vec3(entityData.get(SPAN));
    }

    /** Скільки разів линву вже зачепили: від цього вона дрижить. */
    public int plucked() {
        return entityData.get(PLUCKED);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            discard();
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(span());
        AABB box = new AABB(from, to).inflate(1, 1.2, 1);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, box, e -> Targets.canHurt(owner, e))) {
            if (falls < STRENGTH && LightRayEntity.distance(target.position(), from, to) < 0.35 + target.getBbWidth() / 2
                    && Math.abs(target.getY() - heightAt(target.position(), from, to)) < 0.9
                    && tickCount >= tripped.getOrDefault(target.getUUID(), 0)) {
                trip(owner, target);
            }
        }
        if (falls >= STRENGTH) {
            ((ServerLevel) level()).sendParticles(ModParticles.THREAD.get(), getX(), getY() + 0.4, getZ(), 12, 0.3, 0.2, 0.3, 0.1);
            discard();
        }
    }

    private static double heightAt(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double flat = way.horizontalDistanceSqr();
        double t = flat == 0 ? 0 : Mth.clamp(((point.x - from.x) * way.x + (point.z - from.z) * way.z) / flat, 0, 1);
        return from.y + way.y * t;
    }

    private void trip(ServerPlayer owner, LivingEntity target) {
        falls++;
        tripped.put(target.getUUID(), tickCount + REST);
        entityData.set(PLUCKED, falls);
        Targets.hurt(owner, this, target, damage);
        Tangle.add(target, 1);
        target.addEffect(new MobEffectInstance(ModEffects.STAGGER, STAGGER_TICKS, 0, false, true, true), owner);
        Vec3 forward = Vec3.directionFromRotation(0, target.getYRot());
        Targets.push(target, forward.scale(0.25).add(0, 0.12, 0));
        level().playSound(null, target.blockPosition(), ModSounds.KNOT_PLUCK.get(), SoundSource.PLAYERS, 1, 0.9f + falls * 0.08f);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(position(), position().add(span())).inflate(1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOLDER, -1);
        builder.define(SPAN, new Vector3f());
        builder.define(PLUCKED, 0);
    }
}
