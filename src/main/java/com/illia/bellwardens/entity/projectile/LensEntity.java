package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.glass.Fragile;
import com.illia.bellwardens.technique.glass.Shards;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Лінза висить над полем і збирає світло в палючу цятку. Цятка повзе до найближчого ворога, від неї можна втекти. */
public final class LensEntity extends AbilityEntity implements Fragile {
    public static final double HEIGHT = 5;
    private static final EntityDataAccessor<Vector3f> FOCUS =
            SynchedEntityData.defineId(LensEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> LIFE =
            SynchedEntityData.defineId(LensEntity.class, EntityDataSerializers.INT);
    private static final double RANGE = 18;
    private static final double CRAWL = 0.13;
    private static final double SPOT = 1.1;
    private static final int GATHERING = 12;
    private static final int BURN_INTERVAL = 10;

    private float reach;
    /** Цятка на землі відносно лінзи: зараз і тік тому, для плавного малювання. */
    private Vec3 focus = new Vec3(0, -HEIGHT, 0);
    private Vec3 previousFocus = focus;

    public LensEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static LensEntity create(AbilityContext context) {
        LensEntity lens = new LensEntity(ModEntities.LENS.get(), context.level());
        lens.init(context);
        lens.reach = context.radius();
        lens.entityData.set(LIFE, context.stats().duration());
        Vec3 point = Targets.aimedGround(context.player(), RANGE);
        lens.setPos(point.x, point.y + HEIGHT, point.z);
        context.level().playSound(null, lens.blockPosition(), ModSounds.GLASS_LENS.get(), SoundSource.PLAYERS, 1.2f, 1);
        return lens;
    }

    public Vec3 focus(float partialTick) {
        return previousFocus.lerp(focus, partialTick);
    }

    /** Яскравість променя: світло спершу збирається, а наприкінці гасне. */
    public float strength(float partialTick) {
        float age = tickCount + partialTick;
        return Math.clamp(Math.min(age / GATHERING, (entityData.get(LIFE) - age) / 8), 0, 1);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > entityData.get(LIFE)) {
            discard();
            return;
        }
        Vec3 below = new Vec3(getX(), getY() - HEIGHT, getZ());
        Vec3 spot = position().add(focus);
        LivingEntity nearest = Targets.foesAround(owner, below, reach, 4).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(spot))).orElse(null);
        if (nearest != null) {
            Vec3 way = nearest.position().subtract(spot).multiply(1, 0, 1);
            Vec3 next = spot.add(way.length() <= CRAWL ? way : way.normalize().scale(CRAWL));
            double ground = Targets.surface(level(), next.x, next.y, next.z, 1, 3);
            focus = new Vec3(next.x, Double.isNaN(ground) ? next.y : ground, next.z).subtract(position());
            entityData.set(FOCUS, focus.toVector3f());
        }
        if (tickCount > GATHERING && tickCount % BURN_INTERVAL == 0) {
            for (LivingEntity target : Targets.enemiesAround(owner, position().add(focus), SPOT, 2.5)) {
                target.invulnerableTime = 0;
                Targets.hurt(owner, this, target, damage);
                target.igniteForSeconds(2);
            }
        }
    }

    @Override
    protected void clientTick() {
        previousFocus = focus;
        focus = new Vec3(entityData.get(FOCUS));
        Vec3 spot = position().add(focus);
        if (strength(0) > 0.5f) {
            level().addParticle(tickCount % 3 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE,
                    spot.x + random.nextGaussian() * 0.3, spot.y + 0.1, spot.z + random.nextGaussian() * 0.3, 0, 0.03, 0);
        }
    }

    @Override
    public boolean belongsTo(ServerPlayer player) {
        return owner() == player;
    }

    @Override
    public void shatter(ServerPlayer owner) {
        Shards.burst(owner, this, position().add(focus).add(0, 1, 0), 3.5f, damage * 2);
        discard();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, -HEIGHT - 2, 0).inflate(8, 0, 8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FOCUS, new Vector3f(0, (float) -HEIGHT, 0));
        builder.define(LIFE, 100);
    }
}
