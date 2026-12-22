package com.illia.bellwardens.block;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModBlockEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.UnheardSpawner;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Чекання біля свічки: пів хвилини поруч мусить бути гравець, а на світло тим часом сходяться Нечуті. */
public final class WindowCandleBlockEntity extends BlockEntity {
    public static final int WAIT = 600;
    private static final int GUEST_PERIOD = 170;
    private static final double NEAR = 9;
    private static final ResourceKey<LootTable> GIFT = ResourceKey.create(Registries.LOOT_TABLE, Bellwardens.id("gameplay/waiting_gift"));

    private int waited;
    private UUID host;

    public WindowCandleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WINDOW_CANDLE.get(), pos, state);
    }

    private WindowCandleBlock.Phase phase() {
        return getBlockState().getValue(WindowCandleBlock.PHASE);
    }

    private void turn(WindowCandleBlock.Phase phase) {
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(WindowCandleBlock.PHASE, phase));
        setChanged();
    }

    public void light(ServerPlayer player) {
        if (phase() != WindowCandleBlock.Phase.OUT) {
            return;
        }
        waited = 0;
        host = player.getUUID();
        turn(WindowCandleBlock.Phase.WAITING);
        level.playSound(null, worldPosition, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.8f, 1.2f);
        player.displayClientMessage(Component.translatable("message.bellwardens.candle_lit"), true);
    }

    void tick() {
        if (phase() != WindowCandleBlock.Phase.WAITING) {
            return;
        }
        if (!(host != null && level.getPlayerByUUID(host) instanceof ServerPlayer player && player.isAlive()
                && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) < NEAR * NEAR)) {
            turn(WindowCandleBlock.Phase.OUT);
            level.playSound(null, worldPosition, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1, 0.8f);
            return;
        }
        waited++;
        if (waited % GUEST_PERIOD == 0 && level.getDifficulty() != Difficulty.PEACEFUL) {
            UnheardSpawner.appear((ServerLevel) level, player, waited / GUEST_PERIOD == 3 ? UnheardKind.ROCKING_CHAIR : UnheardKind.MITTEN);
        }
        if (waited >= WAIT) {
            meet(player);
        }
    }

    /** Хтось таки прийшов: стукає у двері, лишає подяку й іде далі. */
    private void meet(ServerPlayer player) {
        turn(WindowCandleBlock.Phase.MET);
        ServerLevel server = (ServerLevel) level;
        server.playSound(null, worldPosition, ModSounds.HOUSE_KNOCK.get(), SoundSource.BLOCKS, 1.5f, 1);
        RingOptions.send(server, Vec3.atBottomCenterOf(worldPosition), RingOptions.AMBER, 8);
        LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition)).create(LootContextParamSets.CHEST);
        server.getServer().reloadableRegistries().getLootTable(GIFT).getRandomItems(params).forEach(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
        ResonanceManager.giveXp(player, 45);
        player.sendSystemMessage(Component.translatable("message.bellwardens.candle_met"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Waited", waited);
        if (host != null) {
            tag.putUUID("Host", host);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        waited = tag.getInt("Waited");
        host = tag.hasUUID("Host") ? tag.getUUID("Host") : null;
    }
}
