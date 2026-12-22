package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rime.Frost;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Завірюха: стіна снігу впоперек погляду. Поволі суне вперед, відтісняє ворогів і валить чужі стріли на землю. */
public final class BlizzardEntity extends AbilityEntity {
    private static final double HALF_WIDTH = 4.5;
    private static final double HALF_DEPTH = 1.3;
    private static final double HEIGHT = 3.6;
    private static final double SPEED = 0.05;
    private static final int EFFECT_INTERVAL = 10;
    private static final int BLIND_TICKS = 40;
    private static final int FLAKES = 30;

    private int life;

    public BlizzardEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static BlizzardEntity create(AbilityContext context) {
        BlizzardEntity storm = new BlizzardEntity(ModEntities.BLIZZARD.get(), context.level());
        storm.init(context);
        storm.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 spot = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(3));
        double ground = Targets.surface(context.level(), spot.x, spot.y, spot.z, 1, 3);
        storm.moveTo(spot.x, Double.isNaN(ground) ? player.getY() : ground, spot.z, player.getYRot(), 0);
        context.level().playSound(null, storm.blockPosition(), ModSounds.RIME_BLIZZARD.get(), SoundSource.PLAYERS, 1.2f, 1);
        return storm;
    }

    private Vec3 front() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    private boolean contains(Vec3 point) {
        Vec3 offset = point.subtract(position());
        return Math.abs(offset.dot(front())) < HALF_DEPTH && offset.y > -1 && offset.y < HEIGHT
                && Math.abs(offset.dot(front().yRot(Mth.HALF_PI))) < HALF_WIDTH;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            discard();
            return;
        }
        Vec3 next = position().add(front().scale(SPEED));
        double ground = Targets.surface(level(), next.x, next.y, next.z, 1, 3);
        if (!Double.isNaN(ground) && ground - getY() < 1.3) {
            setPos(next.x, Mth.lerp(0.2, getY(), ground), next.z);
        }
        AABB reach = new AABB(position(), position()).inflate(HALF_WIDTH + 1, HEIGHT, HALF_WIDTH + 1);
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, reach, shot -> shot.getOwner() != owner && contains(shot.position()))) {
            shot.setDeltaMovement(shot.getDeltaMovement().multiply(0.1, 0, 0.1).add(0, -0.2, 0));
            shot.hurtMarked = true;
        }
        if (tickCount % EFFECT_INTERVAL != 0) {
            return;
        }
        for (LivingEntity target : Targets.enemiesAround(owner, position(), HALF_WIDTH + 1, HEIGHT)) {
            if (contains(target.position())) {
                Targets.hurt(owner, this, target, damage);
                Targets.push(target, front().scale(0.35).add(0, 0.05, 0));
                Frost.chill(owner, target);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, false, false, true), owner);
            }
        }
        if (tickCount % (EFFECT_INTERVAL * 3) == 0) {
            Vec3 side = front().yRot(Mth.HALF_PI);
            Frost.draw(owner, position().add(side.scale((random.nextDouble() * 2 - 1) * HALF_WIDTH)), getYRot());
        }
    }

    @Override
    protected void clientTick() {
        Vec3 side = front().yRot(Mth.HALF_PI);
        for (int i = 0; i < FLAKES; i++) {
            Vec3 spot = position().add(side.scale((random.nextDouble() * 2 - 1) * HALF_WIDTH))
                    .add(front().scale((random.nextDouble() * 2 - 1) * HALF_DEPTH)).add(0, random.nextDouble() * HEIGHT, 0);
            // Верхній сніг мчить в один бік, нижній у другий.
            Vec3 wind = side.scale(spot.y - getY() > HEIGHT / 2 ? 0.35 : -0.3);
            level().addParticle(i % 3 == 0 ? ModParticles.FLAKE.get() : ParticleTypes.SNOWFLAKE, spot.x, spot.y, spot.z, wind.x, 0.01, wind.z);
        }
        for (int i = 0; i < 2; i++) {
            Vec3 spot = position().add(side.scale((random.nextDouble() * 2 - 1) * HALF_WIDTH));
            level().addParticle(ParticleTypes.CLOUD, spot.x, spot.y + random.nextDouble() * HEIGHT, spot.z, side.x * 0.12, 0, side.z * 0.12);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
