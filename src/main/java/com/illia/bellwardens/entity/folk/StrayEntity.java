package com.illia.bellwardens.entity.folk;

import com.illia.bellwardens.quest.QuestKind;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.quest.Request;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.VillageDread;
import com.illia.bellwardens.world.zone.QuietZones;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Людина, що заблукала в тиші. Сидить, поки її не покличуть, а тоді йде слідом, аж до того, хто за неї просив. */
public final class StrayEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> LED = SynchedEntityData.defineId(StrayEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double HOME = 9;
    private static final double LOST = 22;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID guide;

    public StrayEntity(EntityType<? extends StrayEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    /** Чи людину покликали й вона йде слідом. */
    public boolean isLed() {
        return entityData.get(LED);
    }

    /** Іде за тим, хто покликав. */
    private final class Follow extends Goal {
        private Follow() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isLed() && guide() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ServerPlayer leader = guide();
            if (leader == null) {
                return;
            }
            getLookControl().setLookAt(leader, 30, 30);
            double away = distanceTo(leader);
            if (away < 2.8) {
                getNavigation().stop();
            } else if (tickCount % 8 == 0) {
                getNavigation().moveTo(leader, away > 8 ? 1.25 : 1);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Follow());
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
    }

    private ServerPlayer guide() {
        return guide != null && level().getPlayerByUUID(guide) instanceof ServerPlayer player && player.isAlive() ? player : null;
    }

    /** Прохання, якого стосується ця людина, у цього гравця. */
    private Request request(ServerPlayer player) {
        Request request = QuestLog.get(player).active();
        return request != null && request.kind() == QuestKind.GUIDE && request.zone().equals(QuietZones.zoneOf(this)) ? request : null;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            follow(server);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Покликати за собою або попросити зачекати. */
    public void follow(ServerPlayer player) {
        boolean wait = isLed() && player.getUUID().equals(guide);
        guide = wait ? null : player.getUUID();
        entityData.set(LED, !wait);
        playSound(ModSounds.FOLK_WAKE.get(), 1, wait ? 0.8f : 1.1f);
        player.displayClientMessage(Component.translatable(wait ? "message.bellwardens.stray_waits" : "message.bellwardens.stray_follows"), true);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 10 != 0 || !isLed()) {
            return;
        }
        ServerPlayer leader = guide();
        if (leader == null || distanceTo(leader) > LOST) {
            entityData.set(LED, false);
            guide = null;
            if (leader != null) {
                leader.displayClientMessage(Component.translatable("message.bellwardens.stray_lost"), true);
            }
            return;
        }
        Request request = request(leader);
        if (request != null && Vec3.atBottomCenterOf(request.giver()).distanceTo(position()) < HOME) {
            ServerLevel level = (ServerLevel) level();
            level.sendParticles(ModParticles.NOTCH.get(), getX(), getY(0.6), getZ(), 20, 0.4, 0.5, 0.4, 0.05);
            playSound(ModSounds.FOLK_WAKE.get(), 1.2f, 1.2f);
            QuestManager.onGuided(level, leader, request.zone());
            discard();
        }
    }

    /** Гравець не може зашкодити їй ненароком. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !(source.getEntity() instanceof Player player && !player.isCreative()) && super.hurt(source, amount);
    }

    /** Не вберегли. Прохання зникає, а село ще довго боятиметься. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                Request request = request(player);
                if (request != null) {
                    VillageDread.of(level).change(request.giver(), 12);
                    QuestManager.drop(player, Component.translatable("message.bellwardens.stray_died"));
                }
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LED, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (guide != null) {
            tag.putUUID("Guide", guide);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        guide = tag.hasUUID("Guide") ? tag.getUUID("Guide") : null;
        entityData.set(LED, guide != null);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation sit = RawAnimation.begin().thenLoop("stray.sit");
        RawAnimation idle = RawAnimation.begin().thenLoop("stray.idle");
        RawAnimation walk = RawAnimation.begin().thenLoop("stray.walk");
        controllers.add(new AnimationController<>(this, "main", 5, state -> state.setAndContinue(!isLed() ? sit : state.isMoving() ? walk : idle)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
