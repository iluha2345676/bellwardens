package com.illia.bellwardens.client.gui.hud;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.render.ClientPlots;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.item.ChalkRodItem;
import com.illia.bellwardens.item.WeathervaneItem;
import com.illia.bellwardens.item.Wind;
import com.illia.bellwardens.item.YokeItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Стан зброї ліворуч від панелі: вода в коромислі, стрілка вітру, крейдяні позначки. */
public final class WeaponHud {
    private static final int SIZE = 22;

    private WeaponHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator() || !ClientConfig.SHOW_HUD.get()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        int x = graphics.guiWidth() / 2 - 148;
        int y = graphics.guiHeight() - 24;
        if (stack.getItem() instanceof YokeItem) {
            frame(graphics, x, y);
            for (int i = 0; i < YokeItem.FULL; i++) {
                int left = x + 3 + i % 2 * 9;
                int top = y + 12 - i / 2 * 9;
                graphics.fill(left, top, left + 7, top + 7, i < YokeItem.water(stack) ? 0xFF6FB6C8 : 0xFF2A3438);
            }
        } else if (stack.getItem() instanceof WeathervaneItem) {
            frame(graphics, x, y);
            float wind = Wind.yaw(minecraft.level, stack);
            boolean with = Wind.along(player.getYRot(), wind) > WeathervaneItem.ANGLE;
            // Стрілка показує вітер відносно погляду: вгору означає «за вітром».
            float turn = (wind - player.getViewYRot(delta.getGameTimeDeltaPartialTick(true))) * Mth.DEG_TO_RAD;
            float cx = x + SIZE / 2f;
            float cy = y + SIZE / 2f;
            float dx = Mth.sin(turn);
            float dy = -Mth.cos(turn);
            int color = with ? 0xFFF0B04E : 0xFF9FC4B4;
            Shapes.line(graphics, cx - dx * 8, cy - dy * 8, cx + dx * 8, cy + dy * 8, 2, color);
            Shapes.line(graphics, cx + dx * 8, cy + dy * 8, cx + dx * 3 - dy * 4, cy + dy * 3 + dx * 4, 2, color);
            Shapes.line(graphics, cx + dx * 8, cy + dy * 8, cx + dx * 3 + dy * 4, cy + dy * 3 - dx * 4, 2, color);
        } else if (stack.getItem() instanceof ChalkRodItem) {
            frame(graphics, x, y);
            int marks = ClientPlots.marks(player);
            int[][] dots = {{11, 4}, {4, 16}, {18, 16}};
            for (int i = 0; i < 3; i++) {
                graphics.fill(x + dots[i][0] - 2, y + dots[i][1] - 2, x + dots[i][0] + 2, y + dots[i][1] + 2, i < marks ? 0xFFF4F0E4 : 0xFF3A4648);
            }
        }
    }

    private static void frame(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + SIZE, y + SIZE, 0xA0142022);
        graphics.renderOutline(x, y, SIZE, SIZE, 0xFF548E7E);
    }
}
