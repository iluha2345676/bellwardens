package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Те, чим кидаються Нечуті: чорнило, дошка або тарілка. */
public final class UnheardShot extends ThrowableItemProjectile {
    private float damage = 2;
    private boolean blinding;

    public UnheardShot(EntityType<? extends UnheardShot> type, Level level) {
        super(type, level);
    }

    /** Кидає дугою, влучаючи туди, де ціль стоїть зараз. */
    public static void launch(Monster owner, Item item, Vec3 from, Vec3 at, int flight, float damage, boolean blinding) {
        UnheardShot shot = new UnheardShot(ModEntities.UNHEARD_SHOT.get(), owner.level());
        shot.setItem(new ItemStack(item));
        shot.setOwner(owner);
        shot.damage = damage;
        shot.blinding = blinding;
        shot.setPos(from);
        Vec3 way = at.subtract(from);
        // Стільки швидкості вгору, щоб сила тяжіння за час польоту повернула снаряд на висоту цілі.
        double lift = way.y / flight + shot.getDefaultGravity() * flight / 2;
        shot.setDeltaMovement(way.x / flight, lift, way.z / flight);
        owner.level().addFreshEntity(shot);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.INK_SAC;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof Enemy) && !(target instanceof UnheardShot);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (getOwner() instanceof Monster owner && hit.getEntity() instanceof LivingEntity target
                && target.hurt(damageSources().mobProjectile(this, owner), damage) && blinding) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50), owner);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), 10, 0.15, 0.15, 0.15, 0.08);
            playSound(blinding ? ModSounds.CLAY_SPLAT.get() : SoundEvents.WOOD_BREAK, 0.7f, blinding ? 1.4f : 1.1f);
            discard();
        }
    }
}
