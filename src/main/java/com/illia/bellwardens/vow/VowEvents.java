package com.illia.bellwardens.vow;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.combat.Awareness;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Стежить за вчинками, які рвуть обітниці, і додає винагороди за дотримане слово. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class VowEvents {
    private static final double COMPANY_RADIUS = 8;

    private VowEvents() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.isAlive()) {
            VowManager.tick(player);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != victim && !(player instanceof FakePlayer)) {
            strike(event, player, victim);
        }
        if (victim instanceof ServerPlayer hurt) {
            event.setAmount(event.getAmount() * (1 - WardenData.get(hurt).vows().boon(Vow.PATIENCE)));
        }
    }

    private static void strike(LivingIncomingDamageEvent event, ServerPlayer player, LivingEntity victim) {
        VowBook book = WardenData.get(player).vows();
        if (book.held().isEmpty() || victim instanceof BrokenWordEntity) {
            return;
        }
        if (book.get(Vow.PATIENCE) != null && !Awareness.hasProvoked(player, victim)) {
            VowManager.tear(player, Vow.PATIENCE);
        }
        if (book.get(Vow.EYES) != null && event.getSource().getDirectEntity() == player && !Targets.isAbility(event.getSource())) {
            if (Awareness.isBehind(player, victim) && !Awareness.isHunting(victim, player)) {
                VowManager.tear(player, Vow.EYES);
            } else {
                event.setAmount(event.getAmount() * (1 + book.boon(Vow.EYES)));
            }
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().has(DataComponents.FOOD)
                && WardenData.get(player).vows().get(Vow.BREAD) != null && !hasCompany(player)) {
            VowManager.tear(player, Vow.BREAD);
        }
    }

    /** Хліб ділять з іншим гравцем, селянином або власною прирученою твариною. */
    private static boolean hasCompany(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(COMPANY_RADIUS),
                other -> other != player && other.isAlive() && (other instanceof Player guest && !guest.isSpectator()
                        || other instanceof AbstractVillager
                        || other instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()))).isEmpty();
    }

    @SubscribeEvent
    public static void onPlant(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getPlacedBlock().is(BlockTags.SAPLINGS)) {
            WardenData data = WardenData.get(player);
            VowBook.Held held = data.vows().get(Vow.TREE);
            if (held != null && !held.done()) {
                data.vows().put(Vow.TREE, held.withDone(true).endangered(false));
                data.markDirty();
                player.displayClientMessage(Component.translatable("message.bellwardens.vow_planted"), true);
            }
        }
    }

    /** Порушене слово, яке здолало свого господаря, забирає борг і йде. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof BrokenWordEntity word
                && word.isOwnedBy(player)) {
            word.depart(player, false);
        }
    }
}
