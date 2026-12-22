package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.client.gui.AbilityTooltip;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.gui.wheel.AbilityIcon;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.expanse.ExpanseTypes;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.technique.Attunement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Вкладка «Лад»: список дев'яти ладів, десятий шлях Безголосих і опис вибраного. */
final class AttunementPage implements CodexPage {
    private static final int ROW = 14;
    private static final int LIST_WIDTH = 108;

    private Attunement selected;

    AttunementPage() {
        Attunement own = WardenData.get(Minecraft.getInstance().player).attunement();
        selected = own == null ? Attunement.TIDE : own;
    }

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        for (Attunement attunement : Attunement.values()) {
            int y = area.y() + attunement.ordinal() * ROW;
            boolean active = attunement == selected;
            if (active || isOver(area, attunement, mouseX, mouseY)) {
                graphics.fill(area.x(), y, area.x() + LIST_WIDTH, y + ROW - 1, active ? 0x40F0A030 : 0x20000000);
            }
            Shapes.notchGlyph(graphics, area.x() + 3, y + 1, attunement.ordinal() + 40, 0xFF000000 | (attunement == Attunement.VOICELESS ? darken(attunement.color()) : attunement.color()));
            graphics.drawString(font, attunement.displayName(), area.x() + 17, y + 3, INK, false);
        }

        int x = area.x() + LIST_WIDTH + 12;
        int width = area.width() - LIST_WIDTH - 12;
        graphics.fill(x - 7, area.y(), x - 6, area.y() + area.height(), 0x50000000);
        graphics.pose().pushPose();
        graphics.pose().translate(x, area.y() + 1, 0);
        graphics.pose().scale(1.5f, 1.5f, 1);
        graphics.drawString(font, selected.displayName(), 0, 0, 0xFF000000 | darken(selected.color()), false);
        graphics.pose().popPose();
        graphics.drawWordWrap(font, selected.description(), x, area.y() + 20, width, INK);
        int below = area.y() + 26 + font.wordWrapHeight(selected.description(), width);
        boolean voiceless = selected == Attunement.VOICELESS;
        graphics.drawWordWrap(font, voiceless ? Component.translatable("codex.bellwardens.no_expanse")
                : Component.translatable("codex.bellwardens.expanse", selected.expanseName()), x, below, width, ACCENT);
        if (mouseX >= x && mouseX < x + width && mouseY >= below && mouseY < below + 10 && ExpanseTypes.of(selected) != null) {
            graphics.renderTooltip(font, font.split(selected.expanseDescription(), 190), mouseX, mouseY);
        }
        Ability hovered = renderAbilities(graphics, area, x, mouseX, mouseY);
        Component note = Component.translatable(data.attunement() == null && !voiceless ? "codex.bellwardens.no_attunement"
                : data.attunement() == selected ? voiceless ? "codex.bellwardens.own_silence" : "codex.bellwardens.own_attunement"
                : voiceless ? "codex.bellwardens.way_to_silence"
                : selected.isAvailable() ? "codex.bellwardens.other_attunement" : "ritual.bellwardens.silent");
        graphics.drawWordWrap(font, note, x, area.y() + area.height() - font.wordWrapHeight(note, width), width, FADED);
        if (hovered != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            AbilityTooltip.lines(hovered, Minecraft.getInstance().player).forEach(line -> lines.add(line.getVisualOrderText()));
            lines.addAll(1, font.split(hovered.description(), 190));
            graphics.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    /** Ряд іконок здібностей вибраного ладу. Повертає ту, що під курсором. */
    private Ability renderAbilities(GuiGraphics graphics, Area area, int x, int mouseX, int mouseY) {
        Ability hovered = null;
        int y = area.y() + 92;
        int column = 0;
        for (Ability ability : ModAbilities.of(selected)) {
            int left = x + column++ * 22;
            graphics.fill(left - 1, y - 1, left + 17, y + 17, 0xD0142022);
            AbilityIcon.render(graphics, ability, left, y, 16, 1);
            if (mouseX >= left && mouseX < left + 16 && mouseY >= y && mouseY < y + 16) {
                hovered = ability;
            }
        }
        return hovered;
    }

    @Override
    public boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        for (Attunement attunement : Attunement.values()) {
            if (isOver(area, attunement, mouseX, mouseY)) {
                selected = attunement;
                return true;
            }
        }
        return false;
    }

    private static boolean isOver(Area area, Attunement attunement, double mouseX, double mouseY) {
        int y = area.y() + attunement.ordinal() * ROW;
        return mouseX >= area.x() && mouseX < area.x() + LIST_WIDTH && mouseY >= y && mouseY < y + ROW - 1;
    }

    /** Знаки світлі, а заголовок на бересті має бути темнішим. */
    private static int darken(int color) {
        return (color >> 1) & 0x7F7F7F;
    }
}
