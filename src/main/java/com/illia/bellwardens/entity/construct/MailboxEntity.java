package com.illia.bellwardens.entity.construct;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.entity.projectile.LetterEntity;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.post.Stamps;
import java.util.Comparator;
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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Поштова скринька. Кожні півтори секунди відправляє лист найближчому адресатові. */
public class MailboxEntity extends AbilityEntity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> FOLDING =
            SynchedEntityData.defineId(MailboxEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FULL =
            SynchedEntityData.defineId(MailboxEntity.class, EntityDataSerializers.BOOLEAN);
    // Ці числа узгоджені з ключами в mailbox.animation.json.
    private static final int RISE_TICKS = 10;
    private static final int FOLD_TICKS = 8;
    private static final int SEND_INTERVAL = 30;
    private static final double RANGE = 8;

    private static final RawAnimation STAND = RawAnimation.begin().thenPlay("mailbox.rise").thenLoop("mailbox.idle");
    private static final RawAnimation SEND = RawAnimation.begin().thenPlay("mailbox.send");
    private static final RawAnimation SHUT = RawAnimation.begin().thenPlayAndHold("mailbox.shut");
    private static final RawAnimation FOLD = RawAnimation.begin().thenPlayAndHold("mailbox.fold");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private double range;
    private int life;
    private int foldedAt = -1;

    public MailboxEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static MailboxEntity create(AbilityContext context) {
        MailboxEntity box = new MailboxEntity(ModEntities.MAILBOX.get(), context.level());
        box.init(context);
        box.life = context.stats().duration();
        box.range = context.stats().radius();
        ServerPlayer player = context.player();
        box.setPos(Targets.aimedGround(player, RANGE));
        box.setYRot(player.getYRot());
        context.level().playSound(null, box.blockPosition(), ModSounds.POST_BOX.get(), SoundSource.PLAYERS, 1, 1);
        return box;
    }

    /** Скринька гравця в цьому ж світі або null. */
    public static MailboxEntity of(ServerPlayer player) {
        for (Entity entity : player.serverLevel().getAllEntities()) {
            if (entity.getClass() == MailboxEntity.class && ((MailboxEntity) entity).owner() == player && !((MailboxEntity) entity).isFolding()) {
                return (MailboxEntity) entity;
            }
        }
        return null;
    }

    public boolean isFolding() {
        return entityData.get(FOLDING);
    }

    /** Чи закрито щілину: повна скринька листів не приймає. */
    public final boolean isFull() {
        return entityData.get(FULL);
    }

    protected final void setFull(boolean full) {
        entityData.set(FULL, full);
    }

    public final void fold() {
        if (!isFolding()) {
            entityData.set(FOLDING, true);
            foldedAt = tickCount;
        }
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (isFolding()) {
            if (tickCount > foldedAt + FOLD_TICKS) {
                discard();
            }
        } else if (tickCount > life) {
            fold();
        } else if (tickCount > RISE_TICKS && tickCount % SEND_INTERVAL == 0) {
            send(owner);
        }
    }

    private void send(ServerPlayer owner) {
        Vec3 slot = position().add(0, 1.5, 0);
        LivingEntity target = Stamps.nearestStamped(owner, position(), range);
        if (target == null) {
            target = Targets.foesAround(owner, position(), range * 0.7, 8).stream()
                    .min(Comparator.comparingDouble(foe -> foe.distanceToSqr(this))).orElse(null);
        }
        if (target != null) {
            Vec3 way = target.position().subtract(position()).normalize().add(0, 0.7, 0);
            level().addFreshEntity(LetterEntity.create(owner, slot, way, target, damage));
            triggerAnim("main", "send");
            level().playSound(null, blockPosition(), ModSounds.POST_LETTER.get(), SoundSource.PLAYERS, 0.7f, 1.15f);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FOLDING, false);
        builder.define(FULL, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 2,
                state -> state.setAndContinue(isFolding() ? FOLD : isFull() ? SHUT : STAND)).triggerableAnim("send", SEND));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
