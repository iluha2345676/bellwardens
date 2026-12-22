package com.illia.bellwardens.client.gui.casting;

import com.illia.bellwardens.casting.Casting;
import com.illia.bellwardens.casting.CastingRecipe;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.item.VoicedItem;
import com.illia.bellwardens.network.PourPayload;
import com.illia.bellwardens.network.StopPourPayload;
import com.illia.bellwardens.registry.ModRecipes;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Екран ливарного столу: праворуч форма, у якій підіймається бронза. Спинити її треба біля позначки. */
public final class CastingScreen extends Screen {
    private static final int WIDTH = 296;
    private static final int HEIGHT = 178;
    private static final int CELL = 22;
    private static final int COLUMNS = 5;
    private static final int MOLD_WIDTH = 46;
    private static final int MOLD_HEIGHT = 92;
    /** Половина ширини порожнини дзвона для кожного рядка форми, знизу вгору, як частка. */
    private static final float[] HOLLOW = {1, 1, 0.93f, 0.87f, 0.83f, 0.8f, 0.78f, 0.77f, 0.76f, 0.75f, 0.73f, 0.7f, 0.63f, 0.48f, 0.2f, 0.2f};

    private final BlockPos table;
    private List<RecipeHolder<CastingRecipe>> recipes = List.of();
    private RecipeHolder<CastingRecipe> selected;
    private boolean pouring;
    private float ticks;
    private float shownLevel;
    /** Результат останнього лиття або -1. */
    private int lastVoice = -1;

    private CastingScreen(BlockPos table) {
        super(Component.translatable("casting.bellwardens.title"));
        this.table = table;
    }

    public static void open(BlockPos table) {
        Minecraft.getInstance().setScreen(new CastingScreen(table));
    }

    @Override
    protected void init() {
        // Порядок як у вкладці творчого режиму: зброя, строї, прикраси.
        recipes = minecraft.level.getRecipeManager().getAllRecipesFor(ModRecipes.CASTING.get()).stream()
                .sorted(Comparator.comparingInt(holder -> Item.getId(holder.value().result().getItem()))).toList();
        if (selected == null && !recipes.isEmpty()) {
            selected = recipes.getFirst();
        }
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        advance(minecraft.getTimer().getRealtimeDeltaTicks());
        int x = left();
        int y = top();
        graphics.drawString(font, title, x + 12, y + 9, 0xF0C98A, false);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < recipes.size(); i++) {
            int cx = cellX(i);
            int cy = cellY(i);
            CastingRecipe recipe = recipes.get(i).value();
            boolean over = isOver(cx, cy, CELL - 2, CELL - 2, mouseX, mouseY);
            int back = recipes.get(i) == selected ? 0xFFB9722C : over ? 0xFF5A4232 : 0xFF3A2A22;
            graphics.fill(cx, cy, cx + CELL - 2, cy + CELL - 2, back);
            graphics.renderItem(recipe.result(), cx + 2, cy + 2);
            if (!recipe.canCast(minecraft.player)) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(cx, cy, cx + CELL - 2, cy + CELL - 2, 0x88201814);
                graphics.pose().popPose();
            }
            if (over) {
                hovered = recipe.result();
            }
        }
        if (selected != null) {
            ItemStack needed = renderRecipe(graphics, selected.value(), x + 132, y + 26, mouseX, mouseY);
            hovered = needed.isEmpty() ? hovered : needed;
            renderMold(graphics, selected.value(), x + 236, y + 28);
            renderButton(graphics, mouseX, mouseY);
        }
        if (!hovered.isEmpty() && !pouring) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        graphics.fill(x - 3, y - 3, x + WIDTH + 3, y + HEIGHT + 3, 0xFF2A1C14);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xFF6A4630);
        // Дошки ящика.
        for (int row = 0; row < HEIGHT; row += 22) {
            graphics.fill(x, y + row, x + WIDTH, y + row + 1, 0xFF4E3222);
            graphics.fill(x, y + row + 1, x + WIDTH, y + row + 2, 0xFF7C5439);
        }
        graphics.fill(x + 6, y + 22, x + 122, y + HEIGHT - 8, 0xFF2A1E18);
        graphics.fill(x + 126, y + 22, x + 224, y + HEIGHT - 8, 0xFFD8CBB0);
        graphics.fill(x + 228, y + 22, x + WIDTH - 6, y + HEIGHT - 8, 0xFF8A4E34);
    }

    /** Перелік речей для лиття. Повертає ту, на яку наведено мишу. */
    private ItemStack renderRecipe(GuiGraphics graphics, CastingRecipe recipe, int x, int y, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        int line = y;
        for (FormattedCharSequence part : font.split(recipe.result().getHoverName(), 88)) {
            graphics.drawString(font, part, x, line, 0xFF2B2A24, false);
            line += 10;
        }
        line += 4;
        for (SizedIngredient needed : recipe.ingredients()) {
            ItemStack[] options = needed.ingredient().getItems();
            if (options.length == 0) {
                continue;
            }
            ItemStack shown = options[(int) (ModShaders.seconds() % options.length)];
            int have = recipe.count(minecraft.player, needed);
            graphics.renderItem(shown, x, line);
            graphics.drawString(font, have + " / " + needed.count(), x + 21, line + 5, have >= needed.count() ? 0xFF2E6A4E : 0xFF9A2A1A, false);
            if (isOver(x, line, 16, 16, mouseX, mouseY)) {
                hovered = shown;
            }
            line += 19;
        }
        Component note = lastVoice >= 0 ? Component.translatable("casting.bellwardens.result", VoicedItem.voiceName(lastVoice))
                : Component.translatable(recipe.hasVoice() ? "casting.bellwardens.hint" : "casting.bellwardens.simple");
        int noteY = top() + HEIGHT - 12 - font.wordWrapHeight(note, 88);
        graphics.drawWordWrap(font, note, x, noteY, 88, lastVoice >= 0 ? 0xFF8A3E12 : 0xFF6A5C46);
        return hovered;
    }

    private void renderMold(GuiGraphics graphics, CastingRecipe recipe, int x, int y) {
        graphics.fill(x, y, x + MOLD_WIDTH, y + MOLD_HEIGHT, 0xFFA8623E);
        int center = x + MOLD_WIDTH / 2;
        int step = MOLD_HEIGHT / HOLLOW.length;
        int height = step * HOLLOW.length;
        float level = recipe.hasVoice() ? shownLevel : 0;
        for (int py = 0; py < height; py++) {
            int part = py / step;
            float width = Mth.lerp((float) (py % step) / step, HOLLOW[part], HOLLOW[Math.min(part + 1, HOLLOW.length - 1)]);
            int half = Math.round(width * (MOLD_WIDTH / 2f - 4));
            int row = y + MOLD_HEIGHT - 2 - py;
            boolean metal = py < level * height;
            int heat = metal ? mix(0xFFE8963C, 0xFFFFE9A0, Mth.clamp(1 - (level * height - py) / 14f, 0, 1)) : 0xFF3A2018;
            graphics.fill(center - half, row, center + half, row + 1, heat);
        }
        if (!recipe.hasVoice()) {
            return;
        }
        band(graphics, x, y, height, Casting.EVEN, 0x50F0C98A);
        band(graphics, x, y, height, Casting.CLEAR, 0xA0FFF2C0);
        int mark = y + MOLD_HEIGHT - 2 - Math.round(Casting.MARK * height);
        graphics.fill(x - 3, mark, x + MOLD_WIDTH + 3, mark + 1, 0xFF6FD0B0);
        if (pouring) {
            int surface = y + MOLD_HEIGHT - 2 - Math.round(level * height);
            graphics.fill(center - 2, y - 5, center + 2, surface, 0xFFFFD27A);
        }
    }

    private static void band(GuiGraphics graphics, int x, int y, int height, float half, int color) {
        int from = y + MOLD_HEIGHT - 2 - Math.round((Casting.MARK + half) * height);
        int to = y + MOLD_HEIGHT - 2 - Math.round((Casting.MARK - half) * height);
        graphics.fill(x, from, x + 4, to, color);
        graphics.fill(x + MOLD_WIDTH - 4, from, x + MOLD_WIDTH, to, color);
    }

    private static int mix(int a, int b, float t) {
        return FastColor.ARGB32.lerp(t, a, b);
    }

    private void renderButton(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean ready = pouring || selected.value().canCast(minecraft.player);
        boolean over = isOverButton(mouseX, mouseY);
        int x = left() + 232;
        int y = top() + HEIGHT - 34;
        graphics.fill(x, y, x + 54, y + 20, !ready ? 0xFF4A3A30 : over ? 0xFFF0B04E : 0xFFC98A3C);
        Component label = Component.translatable(pouring ? "casting.bellwardens.stop" : "casting.bellwardens.pour");
        graphics.drawString(font, label, x + (54 - font.width(label)) / 2, y + 6, ready ? 0xFF2A1C14 : 0xFF8A7A6A, false);
    }

    /** Метал підіймається з кожним кадром, щоб позначку було легко впіймати на око. */
    private void advance(float delta) {
        if (!pouring) {
            return;
        }
        ticks += delta;
        shownLevel = Math.min(1, ticks / selected.value().fill());
        if (shownLevel >= 1) {
            stop();
        }
    }

    private void press() {
        if (pouring) {
            stop();
        } else if (selected != null && selected.value().canCast(minecraft.player)) {
            lastVoice = -1;
            PacketDistributor.sendToServer(new PourPayload(table, selected.id()));
            if (selected.value().hasVoice()) {
                pouring = true;
                ticks = 0;
                shownLevel = 0;
            }
        }
    }

    private void stop() {
        pouring = false;
        lastVoice = Casting.voice(shownLevel);
        PacketDistributor.sendToServer(new StopPourPayload(shownLevel));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (pouring || isOverButton(mouseX, mouseY)) {
            press();
            return true;
        }
        for (int i = 0; i < recipes.size(); i++) {
            if (isOver(cellX(i), cellY(i), CELL - 2, CELL - 2, mouseX, mouseY)) {
                selected = recipes.get(i);
                shownLevel = 0;
                lastVoice = -1;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            press();
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Закрити екран посеред лиття означає спинити метал там, де він є. */
    @Override
    public void removed() {
        if (pouring) {
            stop();
        }
    }

    private int cellX(int index) {
        return left() + 10 + index % COLUMNS * CELL;
    }

    private int cellY(int index) {
        return top() + 27 + index / COLUMNS * CELL;
    }

    private boolean isOverButton(double mouseX, double mouseY) {
        return isOver(left() + 232, top() + HEIGHT - 34, 54, 20, mouseX, mouseY);
    }

    private static boolean isOver(int x, int y, int width, int height, double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
