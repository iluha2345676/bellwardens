package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.glass.Fragile;
import com.illia.bellwardens.technique.glass.Shards;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Видута скляна куля. Ловить ворога, підіймає над землею й лускає: сама, від удару або від співу келиха. */
public final class BubbleEntity extends AbilityEntity implements Fragile {
    private static final EntityDataAccessor<Integer> CAUGHT =
            SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.FLOAT);
    private static final double SPEED = 0.42;
    private static final int FLIGHT = 50;
    private static final double LIFT = 2.2;
    /** Більших за це куля не втримає й лусне одразу. */
    private static final float MAX_WIDTH = 2;

    private int hold;
    private int heldTicks;
    private float burstRadius;
    private float health;

    public BubbleEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static BubbleEntity create(AbilityContext context) {
        BubbleEntity bubble = new BubbleEntity(ModEntities.BUBBLE.get(), context.level());
        bubble.init(context);
        bubble.hold = context.stats().duration();
        bubble.burstRadius = context.radius();
        ServerPlayer player = context.player();
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(1.2)).add(0, -0.9, 0);
        bubble.moveTo(start.x, start.y, start.z, player.getYRot(), 0);
        bubble.setDeltaMovement(look.scale(SPEED));
        context.level().playSound(null, player.blockPosition(), ModSounds.GLASS_BUBBLE.get(), SoundSource.PLAYERS, 1, 1);
        return bubble;
    }

    /** Спійманий ворог або null. */
    public Entity caught() {
        return entityData.get(CAUGHT) == -1 ? null : level().getEntity(entityData.get(CAUGHT));
    }

    /** Поперечник кулі: спершу росте від подиху, а потім обіймає спійманого. */
    public float size(float partialTick) {
        return entityData.get(SIZE) * Math.min(1, (tickCount + partialTick + 2) / 8);
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (entityData.get(CAUGHT) == -1) {
            fly(owner);
        } else if (caught() instanceof LivingEntity target && target.isAlive()) {
            carry(owner, target);
        } else {
            shatter(owner);
        }
    }

    private void fly(ServerPlayer owner) {
        setPos(position().add(getDeltaMovement()));
        LivingEntity target = Targets.enemiesAround(owner, position(), 1.3, 1.8).stream().findFirst().orElse(null);
        if (target != null) {
            if (target.getBbWidth() > MAX_WIDTH || target.isPassenger()) {
                shatter(owner);
                return;
            }
            entityData.set(CAUGHT, target.getId());
            entityData.set(SIZE, Math.max(target.getBbHeight(), target.getBbWidth()) + 0.7f);
            health = target.getHealth();
            level().playSound(null, blockPosition(), ModSounds.GLASS_BUBBLE.get(), SoundSource.PLAYERS, 1, 1.4f);
        } else if (tickCount > FLIGHT || !level().noCollision(getBoundingBox().inflate(-0.35).move(0, 0.3, 0))) {
            shatter(owner);
        }
    }

    private void carry(ServerPlayer owner, LivingEntity target) {
        heldTicks++;
        // Куля крихка: будь-який удар по спійманому її розбиває.
        if (heldTicks > hold || target.getHealth() < health - 0.01f) {
            shatter(owner);
            return;
        }
        double ground = Targets.surface(level(), target.getX(), target.getY(), target.getZ(), 0, 6);
        double goal = (Double.isNaN(ground) ? target.getY() : ground) + LIFT + 0.12 * Math.sin(heldTicks * 0.15);
        Targets.push(target, new Vec3(0, Math.clamp((goal - target.getY()) * 0.25, -0.2, 0.22), 0));
        target.fallDistance = 0;
        setPos(target.getX(), target.getY() + target.getBbHeight() / 2 - getBbHeight() / 2, target.getZ());
    }

    @Override
    public boolean belongsTo(ServerPlayer player) {
        return owner() == player;
    }

    @Override
    public void shatter(ServerPlayer owner) {
        if (caught() instanceof LivingEntity target && target.isAlive()) {
            Shards.add(target, 1);
        }
        Shards.burst(owner, this, position().add(0, getBbHeight() / 2, 0), burstRadius, damage);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CAUGHT, -1);
        builder.define(SIZE, 1.5f);
    }
}
