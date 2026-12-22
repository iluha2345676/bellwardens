package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.data.SkillNode;
import com.illia.bellwardens.data.SkillProgress;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.UnlockSkillPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Вкладка «Навички»: дерево вузлів. Відкриті сяють, закриті вкриті тріщинами, лінії пульсують. */
final class SkillTreePage implements CodexPage {
    private static final int RADIUS = 10;

    @Override
    public void render(GuiGraphics graphics, Font font, Area area, WardenData data, int mouseX, int mouseY) {
        SkillProgress skills = data.skills();
        float time = ModShaders.seconds();
        graphics.fill(area.x(), area.y(), area.x() + area.width(), area.y() + area.height(), 0xD0142022);
        for (SkillNode node : SkillNode.values()) {
            if (node.parent() != null) {
                renderLink(graphics, area, node, skills, time);
            }
        }
        SkillNode hovered = null;
        for (SkillNode node : SkillNode.values()) {
            renderNode(graphics, font, area, node, skills, time);
            if (isOver(area, node, mouseX, mouseY)) {
                hovered = node;
            }
        }
        graphics.drawString(font, Component.translatable("codex.bellwardens.points", skills.points()),
                area.x() + 4, area.y() + 4, 0xFFF0C98A, false);
        if (hovered != null) {
            renderTooltip(graphics, font, hovered, skills, mouseX, mouseY);
        }
    }

    private static void renderLink(GuiGraphics graphics, Area area, SkillNode node, SkillProgress skills, float time) {
        float x1 = x(area, node.parent());
        float y1 = y(area, node.parent());
        float x2 = x(area, node);
        float y2 = y(area, node);
        boolean lit = skills.has(node);
        boolean reachable = skills.isReachable(node);
        int color = lit ? 0xF0B04E : reachable ? 0x6FD0B0 : 0x4A5653;
        float pulse = 0.5f + 0.5f * Mth.sin(time * 3 - node.ordinal());
        Shapes.line(graphics, x1, y1, x2, y2, lit ? 5 : 3, Shapes.alpha(color, lit ? 0.12f + 0.15f * pulse : 0.10f));
        Shapes.line(graphics, x1, y1, x2, y2, 1.2f, Shapes.alpha(color, lit ? 0.95f : 0.6f));
        if (lit || reachable) {
            // Іскра біжить від попереднього вузла до наступного.
            float t = Mth.frac(time * 0.6f + node.ordinal() * 0.23f);
            Shapes.ring(graphics, Mth.lerp(t, x1, x2), Mth.lerp(t, y1, y2), 0, 1.6f, 0xFFFFF0C8);
        }
    }

    private static void renderNode(GuiGraphics graphics, Font font, Area area, SkillNode node, SkillProgress skills, float time) {
        float x = x(area, node);
        float y = y(area, node);
        boolean lit = skills.has(node);
        boolean ready = skills.canUnlock(node);
        if (lit || ready) {
            float pulse = 0.5f + 0.5f * Mth.sin(time * 2.2f + node.ordinal());
            int glow = lit ? 0xF0B04E : 0x6FD0B0;
            Shapes.ring(graphics, x, y, 0, RADIUS + 3 + 2 * pulse, Shapes.alpha(glow, 0.22f));
        }
        Shapes.ring(graphics, x, y, 0, RADIUS, lit ? 0xFF7A4A14 : 0xFF24302F);
        Shapes.ring(graphics, x, y, RADIUS - 1.5f, RADIUS, lit ? 0xFFFFD080 : ready ? 0xFF6FD0B0 : 0xFF55625E);
        Shapes.notchGlyph(graphics, (int) x - 4, (int) y - 5, node.ordinal() + 100, lit ? 0xFFFFF0C8 : 0xFF8FA39B);
        if (!lit && !ready) {
            int crack = 0xFF0C1314;
            Shapes.line(graphics, x - 7, y - 6, x - 1, y - 1, 1, crack);
            Shapes.line(graphics, x - 1, y - 1, x - 3, y + 4, 1, crack);
            Shapes.line(graphics, x - 1, y - 1, x + 7, y + 5, 1, crack);
        }
    }

    private static void renderTooltip(GuiGraphics graphics, Font font, SkillNode node, SkillProgress skills, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        lines.add(node.displayName().copy().withStyle(s -> s.withColor(0xF0C98A)));
        lines.add(node.effect());
        if (skills.has(node)) {
            lines.add(Component.translatable("codex.bellwardens.unlocked").withStyle(s -> s.withColor(0x6FD0B0)));
        } else if (!skills.isReachable(node)) {
            lines.add(Component.translatable("codex.bellwardens.requires", node.parent().displayName()).withStyle(s -> s.withColor(0xC87A5A)));
        } else {
            int color = skills.canUnlock(node) ? 0x6FD0B0 : 0xC87A5A;
            lines.add(Component.translatable("codex.bellwardens.cost", node.cost()).withStyle(s -> s.withColor(color)));
        }
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    @Override
    public boolean click(Area area, WardenData data, double mouseX, double mouseY) {
        for (SkillNode node : SkillNode.values()) {
            if (isOver(area, node, mouseX, mouseY) && data.skills().canUnlock(node)) {
                PacketDistributor.sendToServer(new UnlockSkillPayload(node));
                return true;
            }
        }
        return false;
    }

    private static boolean isOver(Area area, SkillNode node, double mouseX, double mouseY) {
        double dx = mouseX - x(area, node);
        double dy = mouseY - y(area, node);
        return dx * dx + dy * dy <= RADIUS * RADIUS;
    }

    private static float x(Area area, SkillNode node) {
        return area.x() + area.width() * node.x() / 100f;
    }

    private static float y(Area area, SkillNode node) {
        return area.y() + area.height() * node.y() / 100f;
    }
}
