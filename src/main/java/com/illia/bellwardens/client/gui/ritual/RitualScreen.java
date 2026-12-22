package com.illia.bellwardens.client.gui.ritual;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.ChooseAttunementPayload;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Екран ритуалу: дев'ять знаків навколо дзвона. Знаки ладів, які ще мовчать, тьмяні. */
public final class RitualScreen extends Screen {
    private static final float RADIUS_X = 118;
    private static final float RADIUS_Y = 78;
    private static final int HIT = 18;

    private Attunement hovered;

    private RitualScreen() {
        super(Component.translatable("ritual.bellwardens.title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new RitualScreen());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        float cx = width / 2f;
        float cy = height / 2f;
        float time = ModShaders.seconds();
        for (int i = 0; i < 3; i++) {
            float phase = Mth.frac(time * 0.3f + i / 3f);
            Shapes.ring(graphics, cx, cy, phase * 100, phase * 100 + 1.5f, Shapes.alpha(i % 2 == 0 ? 0xF0B04E : 0x6FD0B0, (1 - phase) * 0.35f));
        }
        Attunement current = WardenData.get(minecraft.player).attunement();
        hovered = null;
        for (Attunement attunement : Attunement.BELLS) {
            float angle = Mth.TWO_PI * attunement.ordinal() / Attunement.BELLS.size() - Mth.HALF_PI;
            float x = cx + Mth.cos(angle) * RADIUS_X;
            float y = cy + Mth.sin(angle) * RADIUS_Y;
            boolean available = attunement.isAvailable();
            boolean over = Math.hypot(mouseX - x, mouseY - y) < HIT;
            if (over) {
                hovered = attunement;
            }
            if (available) {
                Shapes.ring(graphics, x, y, 0, over ? 21 : 18, Shapes.alpha(attunement.color(), over ? 0.5f : 0.28f));
            }
            graphics.pose().pushPose();
            graphics.pose().translate(x - 9, y - 11, 0);
            graphics.pose().scale(2, 2, 1);
            Shapes.notchGlyph(graphics, 0, 0, attunement.ordinal() + 40, available ? 0xFF000000 | attunement.color() : 0x60808C88);
            graphics.pose().popPose();
            if (attunement == current) {
                Shapes.ring(graphics, x, y, 21, 22.5f, 0xFFF0B04E);
            }
        }
        renderCenter(graphics, current);
        graphics.drawCenteredString(font, title, width / 2, Math.max(4, (int) (cy - RADIUS_Y - 38)), 0xF0C98A);
    }

    private void renderCenter(GuiGraphics graphics, Attunement current) {
        int cx = width / 2;
        int cy = height / 2;
        if (hovered == null) {
            graphics.drawCenteredString(font, Component.translatable("ritual.bellwardens.hint", ServerConfig.RITUAL_COST.get()), cx, cy - 4, 0xBFD8CC);
            return;
        }
        graphics.drawCenteredString(font, hovered.displayName(), cx, cy - 32, 0xF0C98A);
        int y = cy - 18;
        for (FormattedCharSequence line : font.split(hovered.description(), 170)) {
            graphics.drawCenteredString(font, line, cx, y, 0xD8E6DE);
            y += 10;
        }
        String state = hovered == current ? "ritual.bellwardens.current"
                : hovered.isAvailable() ? "ritual.bellwardens.choose" : "ritual.bellwardens.silent";
        graphics.drawCenteredString(font, Component.translatable(state), cx, y + 4, hovered.isAvailable() ? 0x6FD0B0 : 0x9A8A76);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (hovered != null && hovered.isAvailable() && hovered != WardenData.get(minecraft.player).attunement()) {
            PacketDistributor.sendToServer(new ChooseAttunementPayload(hovered));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
