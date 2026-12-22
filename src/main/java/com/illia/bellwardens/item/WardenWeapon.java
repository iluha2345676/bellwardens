package com.illia.bellwardens.item;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.SimpleTier;

/** Основа зброї моду: властивість діє сама, а прийом виконується, коли присісти й натиснути праву кнопку. */
public abstract class WardenWeapon extends SwordItem implements VoicedItem {
    public static final Tier BRONZE = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 900, 6.5f, 2.5f, 16,
            () -> Ingredient.of(ModItems.BELL_BRONZE_INGOT));

    private final float cost;
    private final int cooldown;

    protected WardenWeapon(Properties properties, float damage, float speed, float cost, int cooldown) {
        this(properties, SwordItem.createAttributes(BRONZE, damage - 1 - BRONZE.getAttackDamageBonus(), speed - 4), cost, cooldown);
    }

    protected WardenWeapon(Properties properties, ItemAttributeModifiers attributes, float cost, int cooldown) {
        super(BRONZE, properties.attributes(attributes));
        this.cost = cost;
        this.cooldown = cooldown;
    }

    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer server) {
            perform(server, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Прийом разом із витратою й перезарядкою. Повертає true, якщо він відбувся. */
    public final boolean perform(ServerPlayer player, ItemStack stack) {
        if (!isReady(player, stack)) {
            return false;
        }
        if (!ResonanceManager.spend(player, cost)) {
            player.displayClientMessage(ResonanceManager.lacking(WardenData.get(player)), true);
            return false;
        }
        activate(player, stack);
        player.getCooldowns().addCooldown(this, cooldown);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        return true;
    }

    /** Чи має прийом зараз сенс. Якщо ні, відгін не витрачається. */
    protected boolean isReady(ServerPlayer player, ItemStack stack) {
        return true;
    }

    protected abstract void activate(ServerPlayer player, ItemStack stack);

    /** Множник звичайного удару цією зброєю. */
    public float strike(ServerPlayer player, LivingEntity target, ItemStack stack) {
        return 1;
    }

    /** Шкода прийому з урахуванням голосу, виходу гравця й конфігу. */
    protected static float power(ServerPlayer player, ItemStack stack, float damage) {
        return damage * (1 + DAMAGE * VoicedItem.voice(stack)) * WardenData.get(player).output()
                * ServerConfig.DAMAGE_MULTIPLIER.get().floatValue();
    }

    /** Зміна даних предмета не має смикати його в руці. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !before.is(now.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        VoicedItem.describe(stack, lines);
        lines.add(Component.translatable(getDescriptionId() + ".passive").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(getDescriptionId() + ".active").withColor(0x86BEA8));
        lines.add(Component.translatable("tooltip.bellwardens.active", Math.round(cost), cooldown / 20).withStyle(ChatFormatting.DARK_GRAY));
    }
}
