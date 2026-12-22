package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.client.render.UnheardRenderer;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.data.Bestiary;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.registry.ModEntities;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Вкладка «Нечуті»: п'ятнадцять клітинок. Незнайомі істоти показано темним обрисом, про знайомих написано все, що треба для зустрічі. */
final class BestiaryPage implements CodexPage {
    private static final int COLUMNS = 5;
    private static final int CELL = 23;
    private static final int GRID = COLUMNS * CELL;
    private static final int STAGE = 72;
    private static UnheardKind chosen = UnheardKind.MATCH;

    private final Map<UnheardKind, Unheard> figures = new EnumMap<>(UnheardKind.class);

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        Bestiary book = data.bestiary();
        UnheardKind hovered = at(area, mouseX, mouseY);
        UnheardKind shown = hovered == null ? chosen : hovered;
        for (UnheardKind kind : UnheardKind.values()) {
            int x = area.x() + kind.ordinal() % COLUMNS * CELL;
            int y = area.y() + 2 + kind.ordinal() / COLUMNS * CELL;
            graphics.fill(x, y, x + CELL - 2, y + CELL - 2, kind == shown ? 0x55B8651E : 0x222B2A24);
            graphics.fill(x, y + CELL - 3, x + CELL - 2, y + CELL - 2, 0xFF000000 | kind.rank().color());
            figure(graphics, kind, x + (CELL - 2) / 2, y + CELL - 5, 16, book.hasMet(kind), 30);
            if (book.heard(kind) > 0) {
                graphics.fill(x + CELL - 6, y + 1, x + CELL - 3, y + 4, 0xFFB8651E);
            }
        }
        int floor = area.y() + 2 + 3 * CELL + STAGE;
        graphics.fill(area.x() + 14, floor, area.x() + GRID - 16, floor + 1, 0x557A6B52);
        figure(graphics, shown, area.x() + GRID / 2 - 1, floor, STAGE - 14, book.hasMet(shown), 30 + ModShaders.seconds() * 18);
        describe(graphics, font, book, shown, area.x() + GRID + 10, area.y() + 2, area.width() - GRID - 10);
    }

    private static void describe(GuiGraphics graphics, Font font, Bestiary book, UnheardKind kind, int x, int y, int width) {
        if (!book.hasMet(kind)) {
            graphics.drawString(font, Component.translatable("codex.bellwardens.bestiary.unknown"), x, y, INK, false);
            int line = wrap(graphics, font, kind.rank().displayName(), x, y + 11, width, FADED) + 6;
            line = wrap(graphics, font, Component.translatable("codex.bellwardens.bestiary.lore"), x, line, width, INK) + 6;
            wrap(graphics, font, Component.translatable("codex.bellwardens.bestiary.count", book.metCount(), UnheardKind.values().length), x, line, width, FADED);
            return;
        }
        graphics.drawString(font, kind.displayName(), x, y, ACCENT, false);
        int line = wrap(graphics, font, kind.rank().displayName(), x, y + 11, width, FADED) + 3;
        line = wrap(graphics, font, kind.promise(), x, line, width, INK) + 4;
        line = wrap(graphics, font, Component.translatable("codex.bellwardens.bestiary.asks", kind.request()), x, line, width, 0xFF2E6A4E) + 4;
        line = wrap(graphics, font, kind.habit(), x, line, width, INK) + 4;
        wrap(graphics, font, Component.translatable("codex.bellwardens.bestiary.tally", book.heard(kind), book.silenced(kind)), x, line, width, FADED);
    }

    private static int wrap(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color) {
        graphics.drawWordWrap(font, text, x, y, width, color);
        return y + font.wordWrapHeight(text, width);
    }

    /** Модель істоти, вписана у квадрат зі стороною size. Точка (x, y) лежить у неї під ногами. */
    private void figure(GuiGraphics graphics, UnheardKind kind, int x, int y, int size, boolean met, float turn) {
        Unheard unheard = figures.computeIfAbsent(kind, key -> ModEntities.UNHEARD.get(key).get().create(Minecraft.getInstance().level));
        if (unheard == null) {
            return;
        }
        unheard.tickCount = (int) (ModShaders.seconds() * 20);
        unheard.yBodyRot = 0;
        unheard.yBodyRotO = 0;
        unheard.yHeadRot = 0;
        unheard.yHeadRotO = 0;
        float scale = size / Math.max(kind.height() * 1.1f, kind.width() * 1.35f);
        Quaternionf pose = new Quaternionf().rotationXYZ(-0.2f, turn * Mth.DEG_TO_RAD, Mth.PI);
        graphics.flush();
        if (!met) {
            RenderSystem.setShaderColor(0.05f, 0.05f, 0.05f, 1);
        }
        UnheardRenderer.asPortrait(() -> InventoryScreen.renderEntityInInventory(graphics, x, y, scale, new Vector3f(), pose, null, unheard));
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static UnheardKind at(Area area, double mouseX, double mouseY) {
        int column = Mth.floor((mouseX - area.x()) / CELL);
        int row = Mth.floor((mouseY - area.y() - 2) / CELL);
        return column < 0 || column >= COLUMNS || row < 0 || row >= 3 ? null : UnheardKind.values()[row * COLUMNS + column];
    }

    @Override
    public boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        UnheardKind kind = at(area, mouseX, mouseY);
        if (kind != null) {
            chosen = kind;
        }
        return kind != null;
    }
}
