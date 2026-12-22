package com.illia.bellwardens.client.gui.hud;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.zone.ZoneHud;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.entity.folk.StrayEntity;
import com.illia.bellwardens.quest.QuestKind;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.quest.Request;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Взяте прохання ліворуч угорі: що робити, скільки вже зроблено й куди йти. Нижче стан тиші, якщо гравець у ній. */
public final class QuestHud {
    private static final int WIDTH = 132;

    private QuestHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || !ClientConfig.SHOW_HUD.get() || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        int y = 6;
        y += ZoneHud.render(graphics, minecraft.font, 6, y, minecraft.player.tickCount + delta.getGameTimeDeltaPartialTick(false));
        Request request = QuestLog.get(minecraft.player).active();
        if (request != null) {
            renderRequest(graphics, minecraft, request, 6, y);
        }
    }

    private static void renderRequest(GuiGraphics graphics, Minecraft minecraft, Request request, int x, int y) {
        Font font = minecraft.font;
        List<FormattedCharSequence> task = font.split(request.done() ? Component.translatable("quest.bellwardens.return") : request.kind().task(), WIDTH - 12);
        int height = 28 + 9 * task.size();
        graphics.fillGradient(x, y, x + WIDTH, y + height, 0xB02A2118, 0x702A2118);
        graphics.fill(x, y, x + 1, y + height, 0xFF000000 | request.kind().color());
        graphics.drawString(font, request.kind().displayName(), x + 6, y + 4, 0xF0C98A);
        if (request.goal() > 1) {
            String count = request.progress() + "/" + request.goal();
            graphics.drawString(font, count, x + WIDTH - 6 - font.width(count), y + 4, request.done() ? 0x9FE0C0 : 0xFFF1D8);
        }
        int line = y + 15;
        for (FormattedCharSequence each : task) {
            graphics.drawString(font, each, x + 6, line, 0xD8CDB4);
            line += 9;
        }
        if (minecraft.player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        BlockPos target = isLeading(minecraft.player, request) ? request.giver() : request.target();
        double dx = target.getX() + 0.5 - minecraft.player.getX();
        double dz = target.getZ() + 0.5 - minecraft.player.getZ();
        int away = (int) Math.hypot(dx, dz);
        arrow(graphics, x + 11, line + 5, (float) (Mth.atan2(-dx, dz)) - minecraft.player.getYRot() * Mth.DEG_TO_RAD);
        graphics.drawString(font, away < 8 ? Component.translatable("quest.bellwardens.here") : Component.translatable("quest.bellwardens.away", away), x + 21, line + 1, 0xBFD8CC);
    }

    /** Коли людина вже йде слідом, вести її треба назад. */
    private static boolean isLeading(Player player, Request request) {
        return request.kind() == QuestKind.GUIDE && !player.level().getEntitiesOfClass(StrayEntity.class, player.getBoundingBox().inflate(24), StrayEntity::isLed).isEmpty();
    }

    /** Стрілка відносно погляду: вгору означає просто перед очима. */
    private static void arrow(GuiGraphics graphics, float x, float y, float turn) {
        float dx = Mth.sin(turn);
        float dy = -Mth.cos(turn);
        Shapes.line(graphics, x - dx * 5, y - dy * 5, x + dx * 5, y + dy * 5, 1.6f, 0xFFF0B04E);
        for (int side = -1; side <= 1; side += 2) {
            Shapes.line(graphics, x + dx * 5, y + dy * 5, x + dx + dy * 3 * side, y + dy - dx * 3 * side, 1.6f, 0xFFF0B04E);
        }
    }
}
