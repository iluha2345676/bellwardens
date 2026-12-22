package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.post.Stamps;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Лист. Летить дугою до адресата, а влучивши, ставить на ньому марку. */
public final class LetterEntity extends AbilityEntity {
    private static final double SPEED = 0.85;
    private static final double TURN = 0.2;
    private static final int LIFETIME = 60;
    private static final int SOFT_START = 15;

    private LivingEntity addressee;

    public LetterEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** Адресат може бути null: тоді лист летить прямо, доки когось не зустріне. */
    public static LetterEntity create(ServerPlayer owner, Vec3 start, Vec3 direction, LivingEntity addressee, float damage) {
        LetterEntity letter = new LetterEntity(ModEntities.LETTER.get(), owner.level());
        letter.setOwner(owner);
        letter.damage = damage;
        letter.addressee = addressee;
        letter.setPos(start);
        letter.setDeltaMovement(direction.normalize().scale(SPEED));
        letter.face();
        return letter;
    }

    private void face() {
        Vec3 way = getDeltaMovement();
        setYRot((float) Math.toDegrees(-Mth.atan2(way.x, way.z)));
        setXRot((float) Math.toDegrees(-Mth.atan2(way.y, way.horizontalDistance())));
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (addressee != null && addressee.isAlive()) {
            Vec3 way = addressee.position().add(0, addressee.getBbHeight() * 0.6, 0).subtract(position());
            // Що довше лист у дорозі, то крутіше він повертає, тому не кружлятиме довкола.
            double turn = Math.min(1, TURN + tickCount * 0.02);
            setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(SPEED), turn).normalize().scale(SPEED));
        }
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, from, end,
                getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.7),
                e -> e instanceof LivingEntity living && Targets.canHurt(owner, living));
        if (entity != null) {
            deliver(owner, (LivingEntity) entity.getEntity());
        } else if (block.getType() != HitResult.Type.MISS && addressee != null && addressee.isAlive() && tickCount < SOFT_START) {
            // Щойно відправлений лист ковзає вздовж стелі чи стіни й одразу береться за адресу.
            Vec3 way = addressee.position().add(0, addressee.getBbHeight() * 0.6, 0).subtract(from);
            setDeltaMovement(way.normalize().scale(SPEED));
            face();
        } else if (block.getType() != HitResult.Type.MISS || tickCount > LIFETIME) {
            tear();
        } else {
            setPos(to);
            face();
        }
    }

    private void deliver(ServerPlayer owner, LivingEntity target) {
        target.invulnerableTime = 0;
        Targets.hurt(owner, this, target, damage * (Stamps.isStamped(target) ? Stamps.ADDRESSED : 1));
        Stamps.mark(owner, target);
        level().playSound(null, blockPosition(), ModSounds.POST_STAMP.get(), SoundSource.PLAYERS, 0.8f, 1.2f);
        tear();
    }

    private void tear() {
        ((ServerLevel) level()).sendParticles(ModParticles.PAPER.get(), getX(), getY(), getZ(), 6, 0.1, 0.1, 0.1, 0.08);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
