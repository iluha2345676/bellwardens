package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rust.Scrap;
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

/** Двотаврова балка. Падає впоперек погляду, а тоді лежить твердою перешкодою, через яку треба перелазити. */
public final class BeamEntity extends AbilityEntity {
    public static final float HALF_LENGTH = 3.5f;
    public static final float HALF_WIDTH = 0.5f;
    public static final float TALL = 1.1f;
    public static final int FALL_TICKS = 9;
    public static final float DROP = 9;
    private static final double REACH = 1.3;
    private static final int STAGGER_TICKS = 25;

    private int life;

    public BeamEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static BeamEntity create(AbilityContext context) {
        BeamEntity beam = new BeamEntity(ModEntities.BEAM.get(), context.level());
        beam.init(context);
        beam.life = context.stats().duration();
        ServerPlayer player = context.player();
        Vec3 spot = Targets.aimedGround(player, context.stats().radius());
        // Балка лягає рівно вздовж сітки блоків, інакше її не обійти й не вилізти на неї.
        beam.moveTo(spot.x, spot.y, spot.z, player.getDirection().toYRot(), 0);
        context.level().playSound(null, beam.blockPosition(), ModSounds.RUST_CRANE.get(), SoundSource.PLAYERS, 1, 1.3f);
        return beam;
    }

    private boolean liesAlongX() {
        return Math.abs(Mth.wrapDegrees(getYRot())) < 45 || Math.abs(Mth.wrapDegrees(getYRot())) > 135;
    }

    @Override
    protected AABB makeBoundingBox() {
        float x = liesAlongX() ? HALF_LENGTH : HALF_WIDTH;
        float z = liesAlongX() ? HALF_WIDTH : HALF_LENGTH;
        return new AABB(getX() - x, getY(), getZ() - z, getX() + x, getY() + TALL, getZ() + z);
    }

    @Override
    public boolean canBeCollidedWith() {
        return tickCount > FALL_TICKS;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount == FALL_TICKS) {
            land(owner);
        } else if (tickCount > life) {
            Scrap.salvage(owner, position(), 1.6);
            discard();
        }
    }

    private void land(ServerPlayer owner) {
        AABB under = getBoundingBox().inflate(REACH - HALF_WIDTH, 1, REACH - HALF_WIDTH);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, under, entity -> Targets.canHurt(owner, entity))) {
            Targets.hurt(owner, this, target, damage);
            target.addEffect(new MobEffectInstance(ModEffects.STAGGER, STAGGER_TICKS), owner);
            // Відсуває вбік, щоб ніхто не застряг у металі.
            Vec3 way = target.position().subtract(position());
            Vec3 aside = liesAlongX() ? new Vec3(0, 0, way.z < 0 ? -1 : 1) : new Vec3(way.x < 0 ? -1 : 1, 0, 0);
            Targets.push(target, aside.scale(0.5).add(0, 0.25, 0));
        }
        ((ServerLevel) level()).sendParticles(ModParticles.RUST.get(), getX(), getY() + 0.3, getZ(), 30, liesAlongX() ? 2 : 0.4, 0.2, liesAlongX() ? 0.4 : 2, 0.12);
        level().playSound(null, blockPosition(), ModSounds.RUST_BEAM.get(), SoundSource.PLAYERS, 1.4f, 1);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, DROP, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
