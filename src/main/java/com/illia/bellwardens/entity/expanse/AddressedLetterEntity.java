package com.illia.bellwardens.entity.expanse;

import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseFixture;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.post.PostRhythm;
import com.illia.bellwardens.technique.post.Stamps;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Лист із «Останньої адреси». Пливе за своїм адресатом, але відкрита скринька на шляху його перехопить. */
public final class AddressedLetterEntity extends AbilityEntity implements ExpanseFixture {
    private static final double SLOW = 0.13;
    private static final double FAST = 0.46;
    private static final double TURN = 0.11;
    private static final double REACH = 1.3;
    private static final double SLOT = 1.7;

    private LivingEntity addressee;

    public AddressedLetterEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static AddressedLetterEntity create(ServerPlayer owner, Vec3 position, LivingEntity addressee) {
        AddressedLetterEntity letter = new AddressedLetterEntity(ModEntities.ADDRESSED_LETTER.get(), owner.level());
        letter.setOwner(owner);
        letter.addressee = addressee;
        letter.setPos(position);
        return letter;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        Expanse expanse = ExpanseManager.at(owner);
        if (expanse == null || addressee == null || !addressee.isAlive() || addressee.level() != level()) {
            discard();
            return;
        }
        if (expanse.clash() != null) {
            // Під час зіткнення пошта завмирає разом із ритмом обширу.
            return;
        }
        double speed = Mth.lerp(PostRhythm.journey(expanse.age()), SLOW, FAST);
        Vec3 way = addressee.position().add(0, addressee.getBbHeight() * 0.5, 0).subtract(position());
        setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(speed), TURN));
        setPos(position().add(getDeltaMovement()));
        setYRot((float) Math.toDegrees(-Mth.atan2(getDeltaMovement().x, getDeltaMovement().z)));
        for (SortingBoxEntity box : level().getEntitiesOfClass(SortingBoxEntity.class, getBoundingBox().inflate(SLOT, 3, SLOT))) {
            if (box.position().subtract(position()).horizontalDistance() < SLOT && box.swallow()) {
                discard();
                return;
            }
        }
        // Мить доставки: лист наздогнав або час вийшов, і тоді відстань уже не важить.
        if (way.length() < REACH + addressee.getBbWidth() / 2 || PostRhythm.phase(expanse.age()) == PostRhythm.PERIOD - 1) {
            deliver(owner, expanse);
        }
    }

    private void deliver(ServerPlayer owner, Expanse expanse) {
        if (expanse.strike(addressee)) {
            Stamps.mark(owner, addressee);
        }
        Vec3 spot = addressee.position();
        ((ServerLevel) level()).sendParticles(ModParticles.PAPER.get(), spot.x, spot.y + 1.2, spot.z, 40, 0.5, 0.6, 0.5, 0.25);
        level().playSound(null, addressee.blockPosition(), ModSounds.POST_BURST.get(), SoundSource.PLAYERS, 1.2f, 0.8f);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
