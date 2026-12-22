package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.ShardPayload;
import com.illia.bellwardens.shard.BellShard;
import com.illia.bellwardens.shard.ShardBook;
import com.illia.bellwardens.shard.ShardManager;
import com.illia.bellwardens.vow.VowManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Вкладка «Артефакти»: тріснутий Перший Дзвін із дванадцяти уламків. Біля дзвона уламки беруть на пояс. */
final class ShardPage implements CodexPage {
    static final ResourceLocation PIECES = Bellwardens.id("textures/gui/codex/bell_shards.png");
    /** Один кадр у текстурі та розмір малюнка на сторінці. */
    private static final int FRAME = 128;
    private static final int SIZE = 128;
    /** Куди зсунуто точку, з якої розходяться тріщини, відносно середини малюнка. */
    private static final int CENTER_Y = 8;

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        ShardBook book = data.shards();
        BellShard hovered = at(area, mouseX, mouseY);
        int x = area.x();
        int y = area.y() + 2;
        RenderSystem.enableBlend();
        for (BellShard shard : BellShard.values()) {
            boolean found = book.found().contains(shard);
            boolean worn = book.wears(shard);
            float lift = worn ? 3 + Mth.sin(ModShaders.seconds() * 2 + shard.ordinal()) : shard == hovered ? 1.5f : 0;
            float angle = angle(shard);
            float shade = found ? shard == hovered ? 1.12f : 1 : 0.32f;
            RenderSystem.setShaderColor(Math.min(1, shade), Math.min(1, shade), Math.min(1, shade), found ? 1 : 0.5f);
            graphics.pose().pushPose();
            graphics.pose().translate(Mth.sin(angle) * lift, -Mth.cos(angle) * lift, 0);
            graphics.blit(PIECES, x, y, SIZE, SIZE, shard.ordinal() % 4 * FRAME, shard.ordinal() / 4 * FRAME, FRAME, FRAME, FRAME * 4, FRAME * 3);
            graphics.pose().popPose();
            graphics.flush();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        int right = x + SIZE + 10;
        int width = area.width() - SIZE - 10;
        Component count = Component.translatable("codex.bellwardens.shards.count", book.found().size(), BellShard.values().length);
        graphics.drawString(font, count, right, y, INK, false);
        int slots = ShardManager.slots(Minecraft.getInstance().player);
        graphics.drawString(font, Component.translatable("codex.bellwardens.shards.worn", book.worn().size(), slots), right, y + 11, FADED, false);
        if (hovered != null) {
            renderShard(graphics, font, book, hovered, right, y + 28, width);
        } else {
            renderWorn(graphics, font, book, right, y + 28, width);
        }
    }

    private static void renderShard(GuiGraphics graphics, Font font, ShardBook book, BellShard shard, int x, int y, int width) {
        boolean found = book.found().contains(shard);
        int line = wrap(graphics, font, found ? shard.promise() : Component.translatable("codex.bellwardens.shards.missing", shard.ordinal() + 1), x, y, width, ACCENT) + 4;
        if (!found) {
            wrap(graphics, font, shard.place(), x, line, width, FADED);
            return;
        }
        line = wrap(graphics, font, shard.gift(), x, line, width, 0xFF2E6A4E) + 3;
        line = wrap(graphics, font, shard.price(), x, line, width, 0xFF9A2A1A) + 4;
        if (book.gift(shard) > 1) {
            line = wrap(graphics, font, Component.translatable("codex.bellwardens.shards.neighbour"), x, line, width, INK) + 4;
        }
        boolean bell = VowManager.findBell(Minecraft.getInstance().player) != null;
        String action = !bell ? "need_bell" : book.wears(shard) ? "take_off" : "wear";
        wrap(graphics, font, Component.translatable("codex.bellwardens.shards." + action), x, line, width, FADED);
    }

    private static void renderWorn(GuiGraphics graphics, Font font, ShardBook book, int x, int y, int width) {
        if (book.worn().isEmpty()) {
            wrap(graphics, font, Component.translatable("codex.bellwardens.shards.lore"), x, y, width, INK);
            return;
        }
        int line = y;
        for (BellShard shard : book.worn()) {
            graphics.fill(x, line, x + 2, line + 9, 0xFF000000 | shard.color());
            line = wrap(graphics, font, shard.promise(), x + 6, line, width - 6, INK) + 4;
        }
        if (book.worn().stream().anyMatch(shard -> book.gift(shard) > 1)) {
            wrap(graphics, font, Component.translatable("codex.bellwardens.shards.neighbour"), x, line + 2, width, FADED);
        }
    }

    private static int wrap(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color) {
        graphics.drawWordWrap(font, text, x, y, width, color);
        return y + font.wordWrapHeight(text, width);
    }

    /** Напрям, у якому лежить уламок: перший угорі, далі за годинниковою стрілкою. */
    private static float angle(BellShard shard) {
        return Mth.TWO_PI * shard.ordinal() / BellShard.values().length;
    }

    private static BellShard at(Area area, double mouseX, double mouseY) {
        double dx = mouseX - area.x() - SIZE / 2.0;
        double dy = mouseY - area.y() - 2 - SIZE / 2.0 - CENTER_Y;
        if (Math.abs(dx) > SIZE / 2.0 || Math.abs(dy + CENTER_Y) > SIZE / 2.0) {
            return null;
        }
        int count = BellShard.values().length;
        double turn = Math.atan2(dx, -dy) / Mth.TWO_PI * count;
        return BellShard.values()[Math.floorMod((int) Math.round(turn), count)];
    }

    @Override
    public boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        BellShard shard = at(area, mouseX, mouseY);
        if (shard == null || !data.shards().found().contains(shard)) {
            return false;
        }
        PacketDistributor.sendToServer(new ShardPayload(shard, !data.shards().wears(shard)));
        return true;
    }
}
