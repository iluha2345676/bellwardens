package com.illia.bellwardens.block;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.network.OreEchoPayload;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.BellBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Дзвінцева руда пам'ятає Перший Дзвін: коли поруч б'ють у дзвін, вона озивається крізь камінь. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class OreEcho {
    public static final int RADIUS = 20;
    public static final int LIMIT = 64;
    private static final int PAUSE = 60;
    private static final Map<ServerPlayer, Long> NEXT = new WeakHashMap<>();

    private OreEcho() {}

    @SubscribeEvent
    public static void onUseBell(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSecondaryUseActive() && event.getHand() == InteractionHand.MAIN_HAND
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BellBlock) {
            answer(player, event.getPos());
        }
    }

    /** Надсилає гравцеві всю руду довкола дзвона. Повертає, скільки її озвалося. */
    public static int answer(ServerPlayer player, BlockPos bell) {
        long now = player.level().getGameTime();
        if (now < NEXT.getOrDefault(player, 0L)) {
            return 0;
        }
        NEXT.put(player, now + PAUSE);
        List<BlockPos> ores = new ArrayList<>();
        for (BlockPos pos : BlockPos.withinManhattan(bell, RADIUS, RADIUS, RADIUS)) {
            if (ores.size() < LIMIT && player.level().isLoaded(pos) && player.level().getBlockState(pos).is(ModTags.CHIME_ORES)) {
                ores.add(pos.immutable());
            }
        }
        if (!ores.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new OreEchoPayload(bell, ores));
            player.playNotifySound(ModSounds.ORE_ANSWER.get(), SoundSource.BLOCKS, 0.8f, 1);
        }
        return ores.size();
    }
}
