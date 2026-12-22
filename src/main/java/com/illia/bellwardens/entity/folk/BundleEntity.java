package com.illia.bellwardens.entity.folk;

import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.quest.Request;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.zone.QuietZones;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/** Клунок, який хтось упустив у тиші. В одному з чотирьох лежить те, що просили знайти. */
public final class BundleEntity extends ZoneProp {
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(BundleEntity.class, EntityDataSerializers.BOOLEAN);
    private boolean keepsake;

    public BundleEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void setKeepsake(boolean value) {
        keepsake = value;
    }

    public boolean hasKeepsake() {
        return keepsake;
    }

    public boolean isOpen() {
        return entityData.get(OPEN);
    }

    @Override
    public void touch(ServerPlayer player) {
        if (isOpen()) {
            return;
        }
        Request request = QuestLog.get(player).active();
        UUID zone = QuietZones.zoneOf(this);
        if (keepsake && (request == null || !request.zone().equals(zone))) {
            // Чужу знахідку не забирають: вона чекає на того, кого просили.
            player.displayClientMessage(Component.translatable("message.bellwardens.bundle_other"), true);
            return;
        }
        entityData.set(OPEN, true);
        level().playSound(null, blockPosition(), ModSounds.ZONE_BUNDLE.get(), SoundSource.BLOCKS, 1, 1);
        QuietZones.noise(player, 14);
        if (keepsake) {
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.KEEPSAKES.get(request.story()).get()));
            QuestManager.onFound((ServerLevel) level(), zone);
        } else {
            spawnAtLocation(new ItemStack(random.nextBoolean() ? Items.STRING : ModItems.RAW_CHIME.get()));
            player.displayClientMessage(Component.translatable("message.bellwardens.bundle_empty"), true);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OPEN, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(OPEN, tag.getBoolean("Open"));
        keepsake = tag.getBoolean("Keepsake");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Open", isOpen());
        tag.putBoolean("Keepsake", keepsake);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation shut = RawAnimation.begin().thenLoop("bundle.idle");
        RawAnimation open = RawAnimation.begin().thenPlayAndHold("bundle.open");
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(isOpen() ? open : shut)));
    }
}
