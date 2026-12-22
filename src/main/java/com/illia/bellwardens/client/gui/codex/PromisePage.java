package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.client.render.PromiseRenderer;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Вкладка «Великі обіцянки»: п'ять босів. Кого ще не відпущено, того видно лише обрисом, але обіцянку й спосіб покликати написано завжди. */
final class PromisePage implements CodexPage {
    private static final int ROW = 28;
    private static final int LIST = 34;
    private static final int STAGE = 104;
    private static PromiseKind chosen = PromiseKind.FIELD_WATCH;

    private final Map<PromiseKind, GreatPromise> figures = new EnumMap<>(PromiseKind.class);

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        PromiseKind hovered = at(area, mouseX, mouseY);
        PromiseKind shown = hovered == null ? chosen : hovered;
        for (PromiseKind kind : PromiseKind.values()) {
            int y = area.y() + 2 + kind.ordinal() * ROW;
            boolean done = data.bestiary().fulfilled(kind) > 0;
            graphics.fill(area.x(), y, area.x() + LIST - 6, y + ROW - 3, kind == shown ? 0x55B8651E : 0x222B2A24);
            graphics.fill(area.x(), y + ROW - 4, area.x() + LIST - 6, y + ROW - 3, 0xFF000000 | kind.color());
            graphics.renderItem(new ItemStack(ModItems.REMINDERS.get(kind).get()), area.x() + 6, y + 4);
            if (done) {
                graphics.fill(area.x() + LIST - 11, y + 2, area.x() + LIST - 8, y + 5, 0xFFB8651E);
            }
        }
        int stage = area.x() + LIST + STAGE / 2;
        int floor = area.y() + area.height() - 8;
        graphics.fill(stage - 40, floor, stage + 40, floor + 1, 0x557A6B52);
        figure(graphics, shown, stage, floor, data.bestiary().fulfilled(shown) > 0);
        describe(graphics, font, data, shown, area.x() + LIST + STAGE + 6, area.y() + 2, area.width() - LIST - STAGE - 6);
    }

    private static void describe(GuiGraphics graphics, Font font, WardenData data, PromiseKind kind, int x, int y, int width) {
        int times = data.bestiary().fulfilled(kind);
        int line = wrap(graphics, font, kind.displayName(), x, y, width, ACCENT) + 2;
        line = wrap(graphics, font, kind.promise(), x, line, width, INK) + 4;
        line = wrap(graphics, font, kind.habit(), x, line, width, INK) + 4;
        wrap(graphics, font, times == 0 ? Component.translatable("codex.bellwardens.promises.call")
                : Component.translatable("codex.bellwardens.promises.kept", times), x, line, width, times == 0 ? 0xFF2E6A4E : FADED);
    }

    private static int wrap(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color) {
        graphics.drawWordWrap(font, text, x, y, width, color);
        return y + font.wordWrapHeight(text, width);
    }

    private void figure(GuiGraphics graphics, PromiseKind kind, int x, int y, boolean met) {
        GreatPromise boss = figures.computeIfAbsent(kind, key -> ModEntities.PROMISES.get(key).get().create(Minecraft.getInstance().level));
        if (boss == null) {
            return;
        }
        boss.tickCount = (int) (ModShaders.seconds() * 20);
        boss.yBodyRot = 0;
        boss.yBodyRotO = 0;
        boss.yHeadRot = 0;
        boss.yHeadRotO = 0;
        float scale = Math.min((STAGE - 8) / (kind.width() * 1.7f), 112 / (kind.height() * 1.05f));
        Quaternionf pose = new Quaternionf().rotationXYZ(-0.15f, (30 + ModShaders.seconds() * 14) * Mth.DEG_TO_RAD, Mth.PI);
        graphics.flush();
        if (!met) {
            RenderSystem.setShaderColor(0.05f, 0.05f, 0.05f, 1);
        }
        PromiseRenderer.asPortrait(() -> InventoryScreen.renderEntityInInventory(graphics, x, y, scale, new Vector3f(), pose, null, boss));
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static PromiseKind at(Area area, double mouseX, double mouseY) {
        int row = Mth.floor((mouseY - area.y() - 2) / ROW);
        return mouseX < area.x() || mouseX > area.x() + LIST - 6 || row < 0 || row >= PromiseKind.values().length ? null : PromiseKind.values()[row];
    }

    @Override
    public boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        PromiseKind kind = at(area, mouseX, mouseY);
        if (kind != null) {
            chosen = kind;
        }
        return kind != null;
    }
}
