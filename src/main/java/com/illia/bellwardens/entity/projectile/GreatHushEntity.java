package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Велика тиша: поки вона триває, удари господаря не ранять, а запам'ятовуються. Наприкінці все це звучить водночас. */
public final class GreatHushEntity extends AbilityEntity {
    /** Наскільки проковтнутий удар сильніший за звичайний. */
    private static final float ECHO = 1.4f;
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(GreatHushEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(GreatHushEntity.class, EntityDataSerializers.FLOAT);

    private final Map<UUID, Float> swallowed = new HashMap<>();
    private boolean releasing;

    public GreatHushEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static GreatHushEntity create(AbilityContext context) {
        GreatHushEntity hush = new GreatHushEntity(ModEntities.GREAT_HUSH.get(), context.level());
        hush.init(context);
        hush.entityData.set(LIFE, context.stats().duration());
        hush.entityData.set(RADIUS, context.stats().radius());
        ServerPlayer player = context.player();
        hush.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
        context.level().playSound(null, player.blockPosition(), ModSounds.VOICELESS_HUSH.get(), SoundSource.PLAYERS, 1.2f, 1);
        return hush;
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public boolean covers(Vec3 point) {
        return point.subtract(position()).horizontalDistanceSqr() < radius() * radius() && Math.abs(point.y - getY()) < 6;
    }

    /** Ковтає удар господаря. Повертає true, якщо ціль стоїть у тиші й шкода прийде згодом. */
    public static boolean swallow(ServerPlayer player, LivingEntity target, float amount) {
        for (GreatHushEntity hush : player.level().getEntitiesOfClass(GreatHushEntity.class, target.getBoundingBox().inflate(16))) {
            if (hush.isOwnedBy(player) && !hush.releasing && hush.covers(target.position())) {
                // Кілька ударів того самого помаху не складаються, як і у звичайному бою.
                if (target.invulnerableTime <= 10) {
                    target.invulnerableTime = 20;
                    hush.swallowed.merge(target.getUUID(), amount, Float::sum);
                    ((ServerLevel) hush.level()).sendParticles(ModParticles.LINT.get(), target.getX(), target.getY() + target.getBbHeight() + 0.3,
                            target.getZ(), 5, 0.2, 0.1, 0.2, 0.01);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount < life()) {
            return;
        }
        releasing = true;
        for (LivingEntity target : Targets.enemiesAround(owner, position(), radius() + 6, 8)) {
            float stored = swallowed.getOrDefault(target.getUUID(), 0f) * ECHO;
            if (stored == 0 && !(covers(target.position()) && (target instanceof Enemy || target instanceof Player))) {
                continue;
            }
            target.invulnerableTime = 0;
            Targets.hurt(owner, this, target, stored + damage);
            RingOptions.send(owner.serverLevel(), target.position(), Attunement.VOICELESS.color(), 1.5f + Math.min(3, stored / 15));
        }
        level().playSound(null, blockPosition(), ModSounds.VOICELESS_RETURN.get(), SoundSource.PLAYERS, 1.6f, 1);
        RingOptions.send(owner.serverLevel(), position(), Attunement.VOICELESS.color(), radius());
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIFE, 90);
        builder.define(RADIUS, 8f);
    }
}
