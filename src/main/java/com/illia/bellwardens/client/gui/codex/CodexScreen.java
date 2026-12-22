package com.illia.bellwardens.client.gui.codex;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.KeyBindings;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModSounds;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Берестяний кодекс (клавіша K): сувій, що розгортається, із вісьмома вкладками. */
public final class CodexScreen extends Screen {
    /** Порядок вкладок збігається з порядком іконок в icons.png. */
    public enum Tab {
        ATTUNEMENT(AttunementPage::new),
        SKILLS(SkillTreePage::new),
        VOWS(() -> WardenData.get(Minecraft.getInstance().player).isVoiceless() ? new DegreePage() : new VowPage()),
        ARTIFACTS(ShardPage::new),
        STATS(StatsPage::new),
        BESTIARY(BestiaryPage::new),
        PROMISES(PromisePage::new),
        QUESTS(QuestPage::new);

        private final Supplier<CodexPage> factory;

        Tab(Supplier<CodexPage> factory) {
            this.factory = factory;
        }

        private Component displayName() {
            return Component.translatable("codex.bellwardens.tab." + name().toLowerCase(Locale.ROOT));
        }
    }

    private static final ResourceLocation SCROLL = Bellwardens.id("textures/gui/codex/scroll.png");
    private static final ResourceLocation ROLLER = Bellwardens.id("textures/gui/codex/roller.png");
    private static final ResourceLocation ICONS = Bellwardens.id("textures/gui/codex/icons.png");
    private static final int WIDTH = 320;
    private static final int HEIGHT = 200;
    private static final int ROLLER_WIDTH = 14;
    private static final int ROLLER_HEIGHT = 212;
    private static final int TAB_SIZE = 21;
    private static final float UNROLL_MS = 450;

    private static Tab lastTab = Tab.ATTUNEMENT;

    private Tab tab;
    private CodexPage page;
    private long openedAt;

    public CodexScreen() {
        this(lastTab);
    }

    public CodexScreen(Tab tab) {
        super(Component.translatable("codex.bellwardens.title"));
        select(tab);
    }

    private void select(Tab next) {
        tab = next;
        lastTab = next;
        page = next.factory.get();
    }

    @Override
    public void added() {
        openedAt = Util.getMillis();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CODEX_OPEN.get(), 1f, 0.8f));
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private CodexPage.Area area() {
        return new CodexPage.Area(left() + 20, top() + 40, WIDTH - 40, HEIGHT - 54);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        float progress = Mth.clamp((Util.getMillis() - openedAt) / UNROLL_MS, 0, 1);
        progress = 1 - (1 - progress) * (1 - progress) * (1 - progress);
        int half = Math.round(WIDTH / 2f * progress);
        int center = width / 2;
        int top = top();

        graphics.enableScissor(center - half, 0, center + half, height);
        graphics.blit(SCROLL, left(), top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        renderTabs(graphics, mouseX, mouseY);
        if (progress > 0.6f) {
            page.render(graphics, font, area(), WardenData.get(minecraft.player), mouseX, mouseY);
        }
        graphics.disableScissor();

        int rollerY = top - (ROLLER_HEIGHT - HEIGHT) / 2;
        graphics.blit(ROLLER, center - half - ROLLER_WIDTH + 4, rollerY, 0, 0, ROLLER_WIDTH, ROLLER_HEIGHT, ROLLER_WIDTH, ROLLER_HEIGHT);
        graphics.blit(ROLLER, center + half - 4, rollerY, 0, 0, ROLLER_WIDTH, ROLLER_HEIGHT, ROLLER_WIDTH, ROLLER_HEIGHT);
        Tab hovered = tabAt(mouseX, mouseY);
        if (hovered != null) {
            graphics.renderTooltip(font, hovered.displayName(), mouseX, mouseY);
        }
    }

    private void renderTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        for (Tab each : Tab.values()) {
            int x = tabX(each);
            int y = top() + 6;
            boolean active = each == tab;
            if (active) {
                graphics.fill(x, y + 21, x + TAB_SIZE - 3, y + 23, 0xFFB8651E);
            }
            int color = active ? CodexPage.ACCENT : tabAt(mouseX, mouseY) == each ? CodexPage.INK : CodexPage.FADED;
            graphics.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
            graphics.blit(ICONS, x + 1, y + 3, each.ordinal() * 16, 0, 16, 16, 16 * Tab.values().length, 16);
            graphics.setColor(1, 1, 1, 1);
        }
        Component name = tab.displayName();
        graphics.drawString(font, name, left() + WIDTH - 22 - font.width(name), top() + 14, CodexPage.INK, false);
        Shapes.notchGlyph(graphics, left() + WIDTH - 38 - font.width(name), top() + 12, tab.ordinal() + 60, CodexPage.ACCENT);
    }

    private int tabX(Tab each) {
        return left() + 18 + each.ordinal() * TAB_SIZE;
    }

    private Tab tabAt(double mouseX, double mouseY) {
        if (mouseY < top() + 6 || mouseY >= top() + 30) {
            return null;
        }
        for (Tab each : Tab.values()) {
            if (mouseX >= tabX(each) && mouseX < tabX(each) + TAB_SIZE - 2) {
                return each;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Tab clicked = tabAt(mouseX, mouseY);
        if (button == 0 && clicked != null) {
            if (clicked != tab) {
                select(clicked);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.CODEX_OPEN.get(), 1.4f, 0.4f));
            }
            return true;
        }
        return button == 0 && page.click(area(), WardenData.get(minecraft.player), mouseX, mouseY)
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (KeyBindings.CODEX.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
