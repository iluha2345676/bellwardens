package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Звідки береться брухт: із влучань по металу та зі старого заліза довкола. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class RustEvents {
    /** Блоки, біля яких уламки знаходяться самі: data/bellwardens/tags/block/scrap_metal.json. */
    private static final TagKey<Block> SCRAP_METAL = TagKey.create(Registries.BLOCK, Bellwardens.id("scrap_metal"));
    private static final int SEARCH_TICKS = 100;
    private static final int REACH = 4;

    private RustEvents() {}

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getDirectEntity() instanceof ServerPlayer player
                && event.getEntity() != player && !Targets.isAbility(event.getSource()) && isRustmonger(player)
                && Metal.isMetal(event.getEntity())) {
            Scrap.add(player);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % SEARCH_TICKS == 0 && isRustmonger(player)
                && Scrap.count(player) < Scrap.MAX
                && BlockPos.findClosestMatch(player.blockPosition(), REACH, REACH, pos -> player.level().getBlockState(pos).is(SCRAP_METAL)).isPresent()) {
            Scrap.add(player);
        }
    }

    private static boolean isRustmonger(ServerPlayer player) {
        return WardenData.get(player).attunement() == Attunement.RUST;
    }
}
