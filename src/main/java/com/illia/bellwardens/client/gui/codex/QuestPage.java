package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.folk.Talk;
import com.illia.bellwardens.network.TalkActionPayload;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.quest.Request;
import com.illia.bellwardens.world.Wayfinder;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Вкладка «Прохання»: ліворуч взяте прохання й лічба виконаних, праворуч місця, де на гравця чекають. */
final class QuestPage implements CodexPage {
    private static final int LEFT = 152;
    private static final int ROW = 16;
    private boolean dropping;

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        QuestLog log = QuestLog.get(Minecraft.getInstance().player);
        Request request = log.active();
        int y = area.y() + 2;
        if (request == null) {
            graphics.drawString(font, Component.translatable("codex.bellwardens.quests.none"), area.x(), y, ACCENT, false);
            wrap(graphics, font, Component.translatable("codex.bellwardens.quests.where"), area.x(), y + 13, LEFT, INK);
        } else {
            graphics.drawString(font, request.kind().displayName(), area.x(), y, ACCENT, false);
            y = wrap(graphics, font, request.kind().story(request.story()), area.x(), y + 13, LEFT, INK) + 4;
            y = wrap(graphics, font, request.done() ? Component.translatable("quest.bellwardens.return") : request.kind().task(), area.x(), y, LEFT, 0xFF2E6A4E) + 4;
            wrap(graphics, font, Component.translatable("codex.bellwardens.quests.progress", request.progress(), request.goal(), request.experience()), area.x(), y, LEFT, FADED);
            boolean over = isDrop(area, mouseX, mouseY);
            dropping &= over;
            graphics.drawString(font, Component.translatable(dropping ? "talk.bellwardens.drop_confirm" : "talk.bellwardens.drop"), area.x(), dropY(area), over ? ACCENT : FADED, false);
        }
        int next = QuestManager.MILESTONE - log.done() % QuestManager.MILESTONE;
        graphics.drawString(font, Component.translatable("codex.bellwardens.quests.done", log.done(), next), area.x(), area.y() + area.height() - 9, FADED, false);

        int x = area.x() + LEFT + 12;
        graphics.fill(x - 7, area.y() + 2, x - 6, area.y() + area.height() - 14, 0x407A6B52);
        graphics.drawString(font, Component.translatable("codex.bellwardens.quests.places"), x, area.y() + 2, ACCENT, false);
        for (int i = 0; i < Wayfinder.PLACES.size(); i++) {
            int line = area.y() + 17 + i * ROW;
            boolean over = mouseX >= x && mouseX < area.x() + area.width() && mouseY >= line && mouseY < line + ROW;
            Shapes.notchGlyph(graphics, x, line, i + 140, over ? ACCENT : FADED);
            graphics.drawString(font, Component.translatable("place.bellwardens." + Wayfinder.PLACES.get(i)), x + 14, line + 2, over ? ACCENT : INK, false);
            if (over) {
                graphics.renderTooltip(font, font.split(Component.translatable("place.bellwardens." + Wayfinder.PLACES.get(i) + ".lore"), 190), mouseX, mouseY);
            }
        }
    }

    private static int dropY(Area area) {
        return area.y() + area.height() - 22;
    }

    private static boolean isDrop(Area area, double mouseX, double mouseY) {
        return mouseX >= area.x() && mouseX < area.x() + LEFT && mouseY >= dropY(area) - 2 && mouseY < dropY(area) + 10;
    }

    private static int wrap(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color) {
        graphics.drawWordWrap(font, text, x, y, width, color);
        return y + font.wordWrapHeight(text, width);
    }

    @Override
    public boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        if (QuestLog.get(Minecraft.getInstance().player).active() == null || !isDrop(area, mouseX, mouseY)) {
            return false;
        }
        if (dropping) {
            PacketDistributor.sendToServer(new TalkActionPayload(Optional.empty(), BlockPos.ZERO, Talk.Action.DROP, 0));
        }
        dropping = !dropping;
        return true;
    }
}
