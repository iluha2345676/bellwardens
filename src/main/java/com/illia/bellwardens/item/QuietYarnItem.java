package com.illia.bellwardens.item;

import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.zone.QuietZone;
import com.illia.bellwardens.world.zone.QuietZones;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Тиха пряжа: поглинає весь гомін, який гравець устиг наробити в тихій зоні. */
public final class QuietYarnItem extends Item {
    private static final int PAUSE = 200;

    public QuietYarnItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            QuietZone zone = QuietZones.of(server.serverLevel()).at(server.position());
            if (zone == null) {
                server.displayClientMessage(Component.translatable("message.bellwardens.yarn_useless"), true);
                return InteractionResultHolder.fail(stack);
            }
            zone.hush();
            server.serverLevel().sendParticles(ModParticles.LINT.get(), player.getX(), player.getY(0.5), player.getZ(), 24, 0.6, 0.5, 0.6, 0.02);
            level.playSound(null, player.blockPosition(), ModSounds.ZONE_UNWRAP.get(), SoundSource.PLAYERS, 0.8f, 0.6f);
            player.getCooldowns().addCooldown(this, PAUSE);
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.bellwardens.quiet_yarn.desc").withColor(0x86BEA8));
    }
}
