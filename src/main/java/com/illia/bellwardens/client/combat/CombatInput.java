package com.illia.bellwardens.client.combat;

import com.illia.bellwardens.client.KeyBindings;
import com.illia.bellwardens.combat.Finisher;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.item.WardenWeapon;
import com.illia.bellwardens.network.DodgePayload;
import com.illia.bellwardens.network.PlayerActionPayload;
import com.illia.bellwardens.registry.ModBlocks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Бойове керування: F у такт, права кнопка для завершення чи блоку, подвійне натискання для ривка. */
public final class CombatInput {
    /** Найбільша пауза між двома натисканнями для ривка, у тіках. */
    private static final int DOUBLE_TAP = 7;
    /** Вперед, назад, ліворуч, праворуч. */
    private static final byte[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static final int[] lastTap = {-100, -100, -100, -100};
    private static final boolean[] held = new boolean[4];
    private static int ticks;
    private static boolean guarding;

    private CombatInput() {}

    public static void tick(Minecraft minecraft) {
        ticks++;
        tickBeat(minecraft);
        if (guarding && (!minecraft.options.keyUse.isDown() || minecraft.screen != null || !canHoldGuard(minecraft.player))) {
            guarding = false;
            send(PlayerActionPayload.Action.GUARD_END);
        }
        tickDodge(minecraft);
    }

    /** Множник швидкості: у блоці та під час Другого дихання гравець іде повільно. */
    public static float pace() {
        return guarding ? 0.35f : ClientCombat.breath() != null ? 0.45f : 1;
    }

    private static void tickBeat(Minecraft minecraft) {
        KeyMapping swap = minecraft.options.keySwapOffhand;
        while (KeyBindings.BEAT.consumeClick()) {
            if (ClientCombat.beat() == null) {
                continue;
            }
            ClientCombat.stopBeat();
            send(PlayerActionPayload.Action.BEAT);
            if (swap.same(KeyBindings.BEAT)) {
                swap.consumeClick();
            }
        }
    }

    private static void tickDodge(Minecraft minecraft) {
        Options options = minecraft.options;
        KeyMapping[] keys = {options.keyUp, options.keyDown, options.keyLeft, options.keyRight};
        for (int i = 0; i < keys.length; i++) {
            boolean down = keys[i].isDown();
            if (down && !held[i] && minecraft.screen == null) {
                // Подвійне «вперед» у грі вмикає біг, тому ривком воно стає лише в бою.
                boolean allowed = ClientConfig.DOUBLE_TAP_DODGE.get() && (i > 0 || ClientCombat.isFighting());
                if (allowed && ticks - lastTap[i] <= DOUBLE_TAP) {
                    PacketDistributor.sendToServer(new DodgePayload(DIRECTIONS[i][0], DIRECTIONS[i][1]));
                    lastTap[i] = -100;
                } else {
                    lastTap[i] = ticks;
                }
            }
            held[i] = down;
        }
    }

    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!event.isUseItem() || player == null || player.isSpectator()) {
            return;
        }
        if (player.isShiftKeyDown() && player.getMainHandItem().getItem() instanceof WardenWeapon) {
            // Присівши, гравець виконує прийом зброї, а не блок чи завершення.
            return;
        }
        if (guarding) {
            swallow(event);
        } else if (canHoldGuard(player) && Finisher.forHits(ClientCombat.comboHits()) != null) {
            send(PlayerActionPayload.Action.FINISH);
            ClientCombat.dropCombo();
            player.resetAttackStrengthTicker();
            swallow(event);
        } else if (canHoldGuard(player) && nothingToUse(minecraft, player)) {
            guarding = true;
            send(PlayerActionPayload.Action.GUARD_BEGIN);
            swallow(event);
        }
    }

    private static void swallow(InputEvent.InteractionKeyMappingTriggered event) {
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    /** Блокувати можна зброєю або порожньою рукою, якщо жодна рука не тримає щит, лук чи їжу. */
    private static boolean canHoldGuard(LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        return (main.isEmpty() || isWeapon(main) && main.getUseAnimation() == UseAnim.NONE)
                && player.getOffhandItem().getUseAnimation() == UseAnim.NONE;
    }

    private static boolean isWeapon(ItemStack stack) {
        return stack.getAttributeModifiers().modifiers().stream().anyMatch(entry -> entry.attribute().is(Attributes.ATTACK_DAMAGE));
    }

    /** Двері, скрині, люди й тварини важливіші за блок. */
    private static boolean nothingToUse(Minecraft minecraft, LocalPlayer player) {
        HitResult hit = minecraft.hitResult;
        if (hit instanceof EntityHitResult entityHit) {
            Entity entity = entityHit.getEntity();
            return entity instanceof Enemy || entity instanceof Player;
        }
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = minecraft.level.getBlockState(pos);
            boolean interactive = state.getMenuProvider(minecraft.level, pos) != null || minecraft.level.getBlockEntity(pos) != null
                    || state.is(ModBlocks.CASTING_TABLE) || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)
                    || state.is(BlockTags.BUTTONS) || state.is(BlockTags.BEDS);
            return ClientCombat.isFighting() && !interactive && isWeapon(player.getMainHandItem()) && player.getOffhandItem().isEmpty();
        }
        return true;
    }

    private static void send(PlayerActionPayload.Action action) {
        PacketDistributor.sendToServer(new PlayerActionPayload(action));
    }
}
