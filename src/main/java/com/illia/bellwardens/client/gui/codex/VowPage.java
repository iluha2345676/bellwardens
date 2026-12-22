package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.VowPayload;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowBook;
import com.illia.bellwardens.vow.VowManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Вкладка «Обітниці»: шість мотузок із берестяними бирками. Натиснути можна лише біля дзвона. */
final class VowPage implements CodexPage {
    private static final int CARD_WIDTH = 137;
    private static final int CARD_HEIGHT = 37;
    private static final int GAP = 5;
    private static final int TOP = 15;

    /** Обітниця, яку гравець попросив повернути: друге натискання підтверджує. */
    private Vow releasing;

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        VowBook book = data.vows();
        Component state = book.broken().isEmpty()
                ? Component.translatable("codex.bellwardens.vows.held", book.held().size(), VowManager.limit(data))
                : Component.translatable("codex.bellwardens.vows.debt", book.broken().getFirst().displayName());
        graphics.drawString(font, state, area.x(), area.y() + 1, book.broken().isEmpty() ? INK : 0xFF9A2A1A, false);
        Component notches = Component.translatable("codex.bellwardens.vows.notches", book.notches());
        graphics.drawString(font, notches, area.x() + area.width() - font.width(notches), area.y() + 1, FADED, false);
        Vow hovered = null;
        for (Vow vow : Vow.values()) {
            boolean over = isOver(area, vow, mouseX, mouseY);
            if (over) {
                hovered = vow;
            }
            renderCard(graphics, font, book, vow, x(area, vow), y(area, vow), over);
        }
        if (hovered != releasing) {
            releasing = null;
        }
        boolean bell = VowManager.findBell(Minecraft.getInstance().player) != null;
        Component hint = Component.translatable(bell ? "codex.bellwardens.vows.bell_near" : "codex.bellwardens.vows.bell_far");
        graphics.drawString(font, hint, area.x() + (area.width() - font.width(hint)) / 2, area.y() + area.height() - 8, bell ? ACCENT : FADED, false);
        if (hovered != null) {
            graphics.renderTooltip(font, tooltip(font, data, hovered, bell), mouseX, mouseY);
        }
    }

    private static void renderCard(GuiGraphics graphics, Font font, VowBook book, Vow vow, int x, int y, boolean over) {
        VowBook.Held held = book.get(vow);
        boolean broken = book.broken().contains(vow);
        graphics.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, held != null ? 0x38F0A030 : over ? 0x28000000 : 0x14000000);
        graphics.fill(x, y, x + 2, y + CARD_HEIGHT, 0xFF000000 | (broken ? 0x4A4640 : vow.color()));
        Shapes.ring(graphics, x + 14, y + 13, 0, 9, held != null ? 0xFF3A2A18 : 0x60402C18);
        Shapes.notchGlyph(graphics, x + 11, y + 8, vow.ordinal() + 80, held != null ? 0xFF000000 | vow.color() : 0xFFE8DCC0);
        graphics.drawString(font, vow.displayName(), x + 27, y + 4, held != null ? ACCENT : INK, false);
        Component line = broken ? Component.translatable("codex.bellwardens.vows.broken")
                : held != null ? Component.translatable("codex.bellwardens.vows.day", held.ticks() / VowBook.DAY + 1, ServerConfig.VOW_DAYS.get())
                : book.rest(vow) > 0 ? Component.translatable("codex.bellwardens.vows.rest", VowManager.minutes(book.rest(vow)))
                : vow.brief();
        graphics.drawString(font, line, x + 27, y + 14, broken ? 0xFF9A2A1A : FADED, false);
        renderRope(graphics, x + 5, y + 29, held == null ? -1 : held.strands(), held == null ? 0 : (float) held.ticks() / (ServerConfig.VOW_DAYS.get() * VowBook.DAY));
        for (int i = 0; i < VowBook.MAX_NOTCHES; i++) {
            int left = x + CARD_WIDTH - 14 + i * 4;
            graphics.fill(left, y + 25, left + 2, y + 33, i < book.notches(vow) ? 0xFF8A3E12 : 0x30000000);
        }
    }

    /** Мотузка з трьох пасом. Порвані пасма закінчуються на півдорозі й звисають. */
    private static void renderRope(GuiGraphics graphics, int x, int y, int strands, float progress) {
        int length = CARD_WIDTH - 26;
        if (strands < 0) {
            graphics.fill(x, y, x + length, y + 1, 0x30000000);
            return;
        }
        for (int strand = 0; strand < VowBook.STRANDS; strand++) {
            boolean whole = strand < strands;
            int end = whole ? length : length / 3 + strand * 9;
            for (int step = 0; step < end; step += 2) {
                float wave = Mth.sin(step * 0.28f + strand * Mth.TWO_PI / 3) * 2.4f;
                float droop = whole ? 0 : Math.max(0, step - end + 14) * 0.35f;
                int color = step <= length * progress ? 0xFFC98A3C : 0xFF8C7450;
                graphics.fill(x + step, Math.round(y + wave + droop), x + step + 2, Math.round(y + wave + droop) + 1, whole ? color : 0xFF9A5A40);
            }
        }
    }

    private List<FormattedCharSequence> tooltip(Font font, WardenData data, Vow vow, boolean bell) {
        VowBook.Held held = data.vows().get(vow);
        List<FormattedCharSequence> lines = new ArrayList<>();
        add(lines, font, vow.displayName(), 0xF0C98A);
        add(lines, font, vow.promise(), 0xE8E0CC);
        add(lines, font, vow.condition(), 0xE09A7A);
        for (int tier = 1; tier <= Vow.TIERS; tier++) {
            boolean active = held != null && held.tier() == tier;
            add(lines, font, Component.translatable("codex.bellwardens.vows.tier", tier, vow.reward(tier)), active ? 0x6FD0B0 : 0x7D8E88);
        }
        String action = held != null ? releasing == vow ? "release_confirm" : "release"
                : !data.vows().broken().isEmpty() ? "settle_first" : bell ? "swear" : "need_bell";
        add(lines, font, Component.translatable("codex.bellwardens.vows." + action), releasing == vow ? 0xFF9A7A : 0xBFD8CC);
        return lines;
    }

    private static void add(List<FormattedCharSequence> lines, Font font, Component text, int color) {
        lines.addAll(font.split(text.copy().withStyle(style -> style.withColor(color)), 200));
    }

    @Override
    public boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        for (Vow vow : Vow.values()) {
            if (!isOver(area, vow, mouseX, mouseY)) {
                continue;
            }
            if (data.vows().get(vow) == null) {
                PacketDistributor.sendToServer(new VowPayload(vow, true));
            } else if (releasing == vow) {
                PacketDistributor.sendToServer(new VowPayload(vow, false));
                releasing = null;
            } else {
                releasing = vow;
            }
            return true;
        }
        return false;
    }

    private static int x(Area area, Vow vow) {
        return area.x() + vow.ordinal() % 2 * (CARD_WIDTH + GAP);
    }

    private static int y(Area area, Vow vow) {
        return area.y() + TOP + vow.ordinal() / 2 * (CARD_HEIGHT + GAP - 1);
    }

    private static boolean isOver(Area area, Vow vow, double mouseX, double mouseY) {
        return mouseX >= x(area, vow) && mouseX < x(area, vow) + CARD_WIDTH && mouseY >= y(area, vow) && mouseY < y(area, vow) + CARD_HEIGHT;
    }
}
