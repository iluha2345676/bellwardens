package com.illia.bellwardens.item;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Нагадування: річ із місця, де дали велику обіцянку. Уночі ним торкаються дзвона, і обіцянка приходить сама. */
public final class ReminderItem extends Item {
    private static final int DISTANCE = 10;
    private final PromiseKind kind;

    public ReminderItem(PromiseKind kind, Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.UNCOMMON));
        this.kind = kind;
    }

    /** Дзвін обробив би натискання раніше за предмет, тому діємо ще до нього. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!(context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof BellBlock)) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            Component refusal = remind(player, context.getClickedPos());
            if (refusal == null) {
                stack.consume(1, player);
            } else {
                player.displayClientMessage(refusal, true);
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    /** Кличе боса до дзвона. Повертає причину відмови або null. */
    public Component remind(ServerPlayer player, BlockPos bell) {
        ServerLevel level = player.serverLevel();
        if (ExpanseDimension.is(level) || level.isDay()) {
            return Component.translatable("message.bellwardens.reminder_day");
        }
        if (!level.getEntitiesOfClass(GreatPromise.class, new AABB(bell).inflate(96)).isEmpty()) {
            return Component.translatable("message.bellwardens.reminder_busy");
        }
        BlockPos spot = place(level, kind, player, bell);
        if (spot == null) {
            return Component.translatable("message.bellwardens.reminder_space");
        }
        level.playSound(null, bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 0.6f);
        RingOptions.send(level, Vec3.atBottomCenterOf(bell), kind.color(), 20);
        ModEntities.PROMISES.get(kind).get().spawn(level, spot, MobSpawnType.MOB_SUMMONED).markSummoned();
        return null;
    }

    /** Шукає довкола дзвона вільне місце, спершу з протилежного від гравця боку. */
    private static BlockPos place(ServerLevel level, PromiseKind kind, ServerPlayer player, BlockPos bell) {
        Vec3 center = Vec3.atBottomCenterOf(bell);
        Vec3 way = center.subtract(player.position()).multiply(1, 0, 1).add(0.01, 0, 0).normalize();
        for (int i = 0; i < 16; i++) {
            float turn = (i + 1) / 2 * (i % 2 == 0 ? 1 : -1) * Mth.TWO_PI / 16;
            Vec3 at = center.add(way.yRot(turn).scale(DISTANCE));
            double ground = Targets.surface(level, at.x, at.y, at.z, 6, 14);
            if (!Double.isNaN(ground) && level.noCollision(ModEntities.PROMISES.get(kind).get().getSpawnAABB(at.x, ground + 0.6, at.z))) {
                return BlockPos.containing(at.x, ground + 0.01, at.z);
            }
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(kind.promise().copy().withColor(0xE9C98A));
        lines.add(Component.translatable("item.bellwardens.reminder.desc").withColor(0x86BEA8));
    }
}
