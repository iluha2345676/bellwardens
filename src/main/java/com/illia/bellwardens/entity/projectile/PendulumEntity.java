package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.clock.ClockWork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Маятник. Рама стоїть на землі, а важкий тягар гойдається впоперек погляду й збиває всіх на своєму шляху. */
public final class PendulumEntity extends AbilityEntity implements ClockWork {
    /** Висота осі над землею та довжина стрижня. */
    public static final float PIVOT = 4.6f;
    public static final float ROD = 3.7f;
    /** Повне коливання туди й назад. */
    private static final int PERIOD = 36;
    private static final float SWING = 1.05f;
    private static final int RAISE_TICKS = 8;
    private static final double REACH = 1.35;

    private final Map<UUID, Integer> struck = new HashMap<>();
    private int life;

    public PendulumEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static PendulumEntity create(AbilityContext context, int life) {
        PendulumEntity pendulum = new PendulumEntity(ModEntities.PENDULUM.get(), context.level());
        pendulum.init(context);
        pendulum.life = life;
        ServerPlayer player = context.player();
        Vec3 spot = Targets.aimedGround(player, context.stats().radius());
        pendulum.moveTo(spot.x, spot.y, spot.z, player.getYRot(), 0);
        context.level().playSound(null, pendulum.blockPosition(), ModSounds.CLOCK_PENDULUM.get(), SoundSource.PLAYERS, 1, 1);
        return pendulum;
    }

    /** Відхилення тягаря в радіанах. Сервер і клієнт рахують однаково. */
    public static float angle(float time) {
        float grown = Mth.clamp(time / RAISE_TICKS, 0, 1);
        return SWING * grown * Mth.sin(time * Mth.TWO_PI / PERIOD);
    }

    /** Напрямок, у якому гойдається тягар. */
    private Vec3 across() {
        return Vec3.directionFromRotation(0, getYRot() + 90);
    }

    private Vec3 bob(float time) {
        float angle = angle(time);
        return position().add(across().scale(Mth.sin(angle) * ROD)).add(0, PIVOT - Mth.cos(angle) * ROD, 0);
    }

    @Override
    public void rewind(int ticks) {
        life += ticks;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            ((ServerLevel) level()).sendParticles(ModParticles.COG.get(), getX(), getY() + 2.5, getZ(), 24, 0.4, 1.4, 0.4, 0.1);
            discard();
            return;
        }
        if (tickCount % (PERIOD / 2) == PERIOD / 4) {
            level().playSound(null, blockPosition(), ModSounds.CLOCK_TICK.get(), SoundSource.PLAYERS, 1, tickCount % PERIOD < PERIOD / 2 ? 0.8f : 0.65f);
        }
        Vec3 bob = bob(tickCount);
        Vec3 way = bob.subtract(bob(tickCount - 1));
        for (LivingEntity target : Targets.enemiesAround(owner, bob, REACH, 1.8)) {
            Integer last = struck.get(target.getUUID());
            if (last == null || tickCount - last >= PERIOD / 2) {
                struck.put(target.getUUID(), tickCount);
                Targets.hurt(owner, this, target, damage);
                Targets.push(target, way.multiply(1, 0, 1).normalize().scale(1.1).add(0, 0.35, 0));
                level().playSound(null, target.blockPosition(), ModSounds.CLOCK_PENDULUM.get(), SoundSource.PLAYERS, 1, 1.4f);
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
