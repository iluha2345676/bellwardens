package com.illia.bellwardens.technique;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.BodyReinforcement;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.network.ModNetwork;
import com.illia.bellwardens.network.OpenRitualPayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ритуал біля звичайного дзвона, присівши. Аметистові уламки дають вибрати лад. Вовна обмотує язик дзвона назавжди:
 * гравець віддає голос і стає Безголосим.
 */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class AttunementRitual {
    private static final double MAX_DISTANCE_SQR = 64;
    /** Скільки вовни йде на язик дзвона. */
    private static final int WOOL_COST = 4;

    private AttunementRitual() {}

    @SubscribeEvent
    public static void onUseBell(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getEntity().isSecondaryUseActive() || !(event.getItemStack().is(Items.AMETHYST_SHARD) || event.getItemStack().is(ItemTags.WOOL))
                || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BellBlock)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getEntity() instanceof ServerPlayer player) {
            if (event.getItemStack().is(ItemTags.WOOL)) {
                beginSilence(player, event.getPos());
            } else {
                begin(player, event.getPos());
            }
        }
    }

    public static void begin(ServerPlayer player, BlockPos bell) {
        if (!hasOffering(player, null)) {
            player.displayClientMessage(Component.translatable("message.bellwardens.ritual_cost",
                    ServerConfig.RITUAL_COST.get()), true);
            return;
        }
        WardenData.get(player).setRitualBell(bell);
        PacketDistributor.sendToPlayer(player, new OpenRitualPayload(false));
        player.level().playSound(null, bell, ModSounds.TIDE_TOLL.get(), SoundSource.BLOCKS, 0.7f, 1.4f);
    }

    /** Прощання з голосом. Поки за гравцем ходить порушене слово, піти в тишу не можна. */
    public static void beginSilence(ServerPlayer player, BlockPos bell) {
        WardenData data = WardenData.get(player);
        String refusal = data.isVoiceless() ? "already_voiceless" : !data.vows().broken().isEmpty() ? "vow_debt"
                : hasOffering(player, Attunement.VOICELESS) ? null : "wool_cost";
        if (refusal != null) {
            player.displayClientMessage(Component.translatable("message.bellwardens." + refusal, WOOL_COST), true);
            return;
        }
        data.setRitualBell(bell);
        PacketDistributor.sendToPlayer(player, new OpenRitualPayload(true));
        player.level().playSound(null, bell, ModSounds.VOICELESS_WOOL.get(), SoundSource.BLOCKS, 1, 0.7f);
    }

    /** Завершує ритуал. Повертає true, якщо лад змінено. */
    public static boolean choose(ServerPlayer player, Attunement attunement) {
        WardenData data = WardenData.get(player);
        BlockPos bell = data.ritualBell();
        data.setRitualBell(null);
        if (bell == null || !attunement.isAvailable() || attunement == data.attunement() || !hasOffering(player, attunement)
                || attunement == Attunement.VOICELESS && !data.vows().broken().isEmpty()
                || player.distanceToSqr(Vec3.atCenterOf(bell)) > MAX_DISTANCE_SQR
                || !(player.level().getBlockState(bell).getBlock() instanceof BellBlock)) {
            return false;
        }
        if (!player.hasInfiniteMaterials()) {
            player.getInventory().clearOrCountMatchingItems(stack -> isOffering(stack, attunement),
                    cost(attunement), player.inventoryMenu.getCraftSlots());
        }
        awaken(player, attunement);
        return true;
    }

    /** Дає випадковий лад із тих, що вже мають здібності. */
    public static void awakenRandom(ServerPlayer player) {
        List<Attunement> available = Attunement.BELLS.stream().filter(Attunement::isAvailable).toList();
        if (!available.isEmpty()) {
            awaken(player, available.get(player.getRandom().nextInt(available.size())));
        }
    }

    public static void awaken(ServerPlayer player, Attunement attunement) {
        BodyReinforcement.stop(player);
        ResonanceManager.clearExhaustion(player);
        WardenData.get(player).setAttunement(attunement);
        player.sendSystemMessage(attunement == Attunement.VOICELESS ? Component.translatable("message.bellwardens.voice_given")
                : Component.translatable("message.bellwardens.awakened", attunement.displayName()));
        RingOptions.send(player.serverLevel(), player.position(), attunement.color(), 6);
        player.level().playSound(null, player.blockPosition(), 
                attunement == Attunement.VOICELESS ? ModSounds.VOICELESS_VOW.get() : ModSounds.SKILL_UNLOCK.get(), SoundSource.PLAYERS, 1, 0.8f);
        ModNetwork.syncData(player);
    }

    private static boolean isOffering(ItemStack stack, Attunement attunement) {
        return attunement == Attunement.VOICELESS ? stack.is(ItemTags.WOOL) : stack.is(Items.AMETHYST_SHARD);
    }

    private static int cost(Attunement attunement) {
        return attunement == Attunement.VOICELESS ? WOOL_COST : ServerConfig.RITUAL_COST.get();
    }

    private static boolean hasOffering(ServerPlayer player, Attunement attunement) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (isOffering(stack, attunement)) {
                count += stack.getCount();
            }
        }
        return player.hasInfiniteMaterials() || count >= cost(attunement);
    }
}
