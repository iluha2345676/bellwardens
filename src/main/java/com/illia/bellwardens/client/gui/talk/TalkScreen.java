package com.illia.bellwardens.client.gui.talk;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.entity.folk.Barter;
import com.illia.bellwardens.entity.folk.FolkEntity;
import com.illia.bellwardens.entity.folk.FolkKind;
import com.illia.bellwardens.entity.folk.Talk;
import com.illia.bellwardens.network.TalkActionPayload;
import com.illia.bellwardens.quest.Offer;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.quest.Request;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.Wayfinder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Розмова на бересті: ліворуч співрозмовник і те, про що можна спитати, праворуч його слова, прохання або обмін. */
public final class TalkScreen extends Screen {
    private static final ResourceLocation SCROLL = Bellwardens.id("textures/gui/codex/scroll.png");
    private static final int WIDTH = 320;
    private static final int HEIGHT = 200;
    private static final int COLUMN = 108;
    /** Нижче від верхньої насічки сувою, щоб вона не перекреслювала слова. */
    private static final int CONTENT = 36;
    private static final int ROW = 13;
    private static final int CARD = 49;
    private static final int TRADE = 24;
    private static final int INK = 0xFF2B2A24;
    private static final int FADED = 0xFF7A6B52;
    private static final int ACCENT = 0xFF8A3E12;
    private static final int GREEN = 0xFF2E6A4E;

    /** Що зараз показано праворуч. */
    private enum Pane { SPEECH, REQUESTS, BARTER }

    /** Рядок ліворуч: напис і дія. */
    private record Choice(Component label, Runnable action) {}

    private final FolkKind kind;
    private final BlockPos source;
    private final List<Offer> offers;
    private final List<Choice> choices = new ArrayList<>();
    private Pane pane;
    private Component speech;
    private long spokenAt;
    private boolean dropping;
    private FolkEntity figure;

    private TalkScreen(FolkKind kind, BlockPos source, List<Offer> offers) {
        super(kind == null ? Component.translatable("block.bellwardens.request_board") : kind.displayName());
        this.kind = kind;
        this.source = source;
        this.offers = offers;
        pane = kind == null ? Pane.REQUESTS : Pane.SPEECH;
        if (kind != null) {
            for (int i = 1; i <= FolkKind.TOPICS; i++) {
                Component answer = kind.line("answer." + i);
                choices.add(new Choice(kind.line("topic." + i), () -> say(answer)));
            }
            if (kind.offers(FolkKind.Service.REQUESTS)) {
                choices.add(new Choice(Component.translatable("talk.bellwardens.requests"), () -> pane = Pane.REQUESTS));
            }
            choices.add(new Choice(Component.translatable("talk.bellwardens.barter"), () -> pane = Pane.BARTER));
            if (kind.offers(FolkKind.Service.REST)) {
                choices.add(new Choice(Component.translatable("talk.bellwardens.rest"), () -> finish(Talk.Action.REST, 0)));
            }
            if (kind.offers(FolkKind.Service.WAY)) {
                choices.add(new Choice(Component.translatable("talk.bellwardens.way"), () -> finish(Talk.Action.WAY, 0)));
            }
            say(kind.line("hello"));
        }
    }

    public static void open(FolkKind kind, BlockPos source, List<Offer> offers) {
        Minecraft.getInstance().setScreen(new TalkScreen(kind, source, offers));
    }

    private void say(Component text) {
        pane = Pane.SPEECH;
        speech = text;
        spokenAt = Util.getMillis();
    }

    private void send(Talk.Action action, int index) {
        PacketDistributor.sendToServer(new TalkActionPayload(Optional.ofNullable(kind), source, action, index));
    }

    /** Після цієї дії розмова закінчується, бо відповідь видно вже у світі. */
    private void finish(Talk.Action action, int index) {
        send(action, index);
        onClose();
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private int paneLeft() {
        return kind == null ? left() + 22 : left() + 20 + COLUMN + 11;
    }

    private int paneWidth() {
        return left() + WIDTH - 20 - paneLeft();
    }

    private int choiceY(int index) {
        return top() + HEIGHT - 17 - ROW * (choices.size() - index);
    }

    // --- Малювання ---

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.blit(SCROLL, left(), top(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        int x = left() + 20;
        if (kind != null) {
            portrait(graphics, x + COLUMN / 2, choiceY(0) - 17, mouseX);
            graphics.drawString(font, title, x + (COLUMN - font.width(title)) / 2, choiceY(0) - 13, ACCENT, false);
            for (int i = 0; i < choices.size(); i++) {
                boolean over = isOver(mouseX, mouseY, x, choiceY(i), COLUMN, ROW);
                if (over) {
                    graphics.fill(x - 2, choiceY(i), x + COLUMN, choiceY(i) + ROW - 1, 0x33B8651E);
                }
                graphics.fill(x, choiceY(i) + 4, x + 3, choiceY(i) + 7, over ? 0xFFB8651E : 0xFF8C7450);
                graphics.drawString(font, choices.get(i).label(), x + 7, choiceY(i) + 2, over ? ACCENT : INK, false);
            }
            graphics.fill(x + COLUMN + 5, top() + CONTENT - 2, x + COLUMN + 6, top() + HEIGHT - 16, 0x407A6B52);
        } else {
            graphics.drawString(font, title, paneLeft(), top() + 17, ACCENT, false);
        }
        switch (pane) {
            case SPEECH -> renderSpeech(graphics);
            case REQUESTS -> renderRequests(graphics, mouseX, mouseY);
            case BARTER -> renderBarter(graphics, mouseX, mouseY);
        }
    }

    private void portrait(GuiGraphics graphics, int x, int y, int mouseX) {
        if (figure == null) {
            figure = ModEntities.FOLK.get(kind).get().create(minecraft.level);
        }
        if (figure == null) {
            return;
        }
        figure.tickCount = (int) (ModShaders.seconds() * 20);
        float turn = Mth.clamp((x - mouseX) / 6f, -28, 28);
        figure.yBodyRot = figure.yBodyRotO = 180 + turn * 0.5f;
        figure.yHeadRot = figure.yHeadRotO = 180 + turn;
        figure.setYRot(180 + turn);
        float scale = Math.min(38, (y - top() - CONTENT) / 2.05f);
        graphics.fill(x - 34, y, x + 34, y + 1, 0x557A6B52);
        InventoryScreen.renderEntityInInventory(graphics, x, y, scale, new Vector3f(), new Quaternionf().rotationZ(Mth.PI), null, figure);
    }

    /** Слова проступають одне за одним. */
    private void renderSpeech(GuiGraphics graphics) {
        String full = speech.getString();
        int shown = (int) Math.min(full.length(), (Util.getMillis() - spokenAt) / 14);
        int y = top() + CONTENT;
        int letters = 0;
        for (FormattedCharSequence line : font.split(speech, paneWidth())) {
            StringBuilder text = new StringBuilder();
            line.accept((index, style, code) -> {
                text.appendCodePoint(code);
                return true;
            });
            String visible = text.substring(0, Mth.clamp(shown - letters, 0, text.length()));
            graphics.drawString(font, visible, paneLeft(), y, INK, false);
            letters += text.length();
            y += 10;
        }
    }

    private int requestsTop() {
        return top() + CONTENT;
    }

    private void renderRequests(GuiGraphics graphics, int mouseX, int mouseY) {
        Request active = QuestLog.get(minecraft.player).active();
        if (active != null) {
            renderActive(graphics, active, mouseX, mouseY);
            return;
        }
        int x = paneLeft();
        for (int i = 0; i < offers.size(); i++) {
            Offer offer = offers.get(i);
            int y = requestsTop() + i * CARD;
            boolean over = !offer.taken() && isOver(mouseX, mouseY, x, y, paneWidth(), CARD - 3);
            graphics.fill(x, y, x + paneWidth(), y + CARD - 3, over ? 0x38F0A030 : 0x14000000);
            graphics.fill(x, y, x + 2, y + CARD - 3, offer.taken() ? 0x607A6B52 : 0xFF000000 | offer.kind().color());
            graphics.drawString(font, offer.kind().displayName(), x + 6, y + 3, offer.taken() ? FADED : ACCENT, false);
            tier(graphics, x + paneWidth() - 5, y + 3, offer.tier());
            if (offer.taken()) {
                graphics.drawString(font, Component.translatable("talk.bellwardens.taken"), x + 6, y + 15, FADED, false);
                continue;
            }
            int line = y + 12;
            for (FormattedCharSequence part : font.split(offer.kind().story(offer.story()), paneWidth() - 10).stream().limit(3).toList()) {
                graphics.drawString(font, part, x + 6, line, INK, false);
                line += 9;
            }
            Component price = Component.translatable("talk.bellwardens.worth", QuestManager.experience(offer.kind(), offer.tier()));
            graphics.drawString(font, price, x + paneWidth() - 11 - offer.tier() * 4 - font.width(price), y + 3, over ? ACCENT : FADED, false);
        }
    }

    /** Насічки щабля праворуч у картці. */
    private static void tier(GuiGraphics graphics, int right, int y, int tier) {
        for (int i = 0; i < tier; i++) {
            graphics.fill(right - 2 - i * 4, y, right - i * 4, y + 8, 0xFF8A3E12);
        }
    }

    private void renderActive(GuiGraphics graphics, Request request, int mouseX, int mouseY) {
        int x = paneLeft();
        int y = requestsTop();
        graphics.drawString(font, request.kind().displayName(), x, y, ACCENT, false);
        tier(graphics, x + paneWidth(), y, request.tier());
        y = wrap(graphics, request.kind().story(request.story()), x, y + 13, INK) + 5;
        y = wrap(graphics, request.kind().task(), x, y, GREEN) + 5;
        if (!request.done()) {
            wrap(graphics, Component.translatable("talk.bellwardens.progress", request.progress(), request.goal(),
                    Wayfinder.side(source, request.place()), (int) Wayfinder.flat(source, request.place())), x, y, FADED);
        }
        Component action = Component.translatable(request.done() ? "talk.bellwardens.turn_in" : dropping ? "talk.bellwardens.drop_confirm" : "talk.bellwardens.drop");
        button(graphics, action, buttonY(), mouseX, mouseY, request.done());
    }

    private int buttonY() {
        return top() + HEIGHT - 34;
    }

    private void button(GuiGraphics graphics, Component label, int y, int mouseX, int mouseY, boolean warm) {
        boolean over = isOver(mouseX, mouseY, paneLeft(), y, paneWidth(), 16);
        graphics.fill(paneLeft(), y, paneLeft() + paneWidth(), y + 16, over ? 0x60B8651E : warm ? 0x40F0A030 : 0x20000000);
        graphics.drawString(font, label, paneLeft() + (paneWidth() - font.width(label)) / 2, y + 4, over || warm ? ACCENT : INK, false);
    }

    private int wrap(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawWordWrap(font, text, x, y, paneWidth(), color);
        return y + font.wordWrapHeight(text, paneWidth());
    }

    private void renderBarter(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Barter> barters = Barter.of(kind);
        int x = paneLeft();
        ItemStack hovered = ItemStack.EMPTY;
        int start = wrap(graphics, kind.line("barter"), x, top() + CONTENT, FADED) + 6;
        for (int i = 0; i < barters.size(); i++) {
            Barter barter = barters.get(i);
            int y = start + i * TRADE;
            boolean able = barter.canPay(minecraft.player);
            boolean over = isOver(mouseX, mouseY, x, y, paneWidth(), TRADE - 3);
            graphics.fill(x, y, x + paneWidth(), y + TRADE - 3, over && able ? 0x38F0A030 : 0x14000000);
            ItemStack cost = barter.cost().get();
            ItemStack result = barter.result().get();
            graphics.renderItem(cost, x + 5, y + 2);
            graphics.renderItemDecorations(font, cost, x + 5, y + 2);
            Shapes.line(graphics, x + 28, y + 10, x + 42, y + 10, 1.4f, able ? 0xFFB8651E : 0xFFA09070);
            Shapes.line(graphics, x + 38, y + 6, x + 42, y + 10, 1.4f, able ? 0xFFB8651E : 0xFFA09070);
            Shapes.line(graphics, x + 38, y + 14, x + 42, y + 10, 1.4f, able ? 0xFFB8651E : 0xFFA09070);
            graphics.renderItem(result, x + 48, y + 2);
            graphics.renderItemDecorations(font, result, x + 48, y + 2);
            List<FormattedCharSequence> name = font.split(result.getHoverName(), paneWidth() - 72);
            int line = y + (name.size() > 1 ? 2 : 7);
            for (FormattedCharSequence part : name.stream().limit(2).toList()) {
                graphics.drawString(font, part, x + 70, line, able ? INK : FADED, false);
                line += 9;
            }
            if (over) {
                hovered = mouseX < x + 26 ? cost : result;
            }
        }
        barterTop = start;
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private int barterTop;

    // --- Натискання ---

    private static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        for (int i = 0; i < choices.size(); i++) {
            if (isOver(mouseX, mouseY, left() + 20, choiceY(i), COLUMN, ROW)) {
                click();
                dropping = false;
                choices.get(i).action().run();
                return true;
            }
        }
        if (pane == Pane.SPEECH) {
            // Нетерплячим текст показується одразу весь.
            spokenAt = 0;
        } else if (pane == Pane.REQUESTS) {
            clickRequests(mouseX, mouseY);
        } else {
            for (int i = 0; i < Barter.of(kind).size(); i++) {
                if (isOver(mouseX, mouseY, paneLeft(), barterTop + i * TRADE, paneWidth(), TRADE - 3)) {
                    send(Talk.Action.BARTER, i);
                }
            }
        }
        return true;
    }

    private void clickRequests(double mouseX, double mouseY) {
        Request active = QuestLog.get(minecraft.player).active();
        if (active == null) {
            for (int i = 0; i < offers.size(); i++) {
                if (!offers.get(i).taken() && isOver(mouseX, mouseY, paneLeft(), requestsTop() + i * CARD, paneWidth(), CARD - 3)) {
                    finish(Talk.Action.TAKE, i);
                    return;
                }
            }
        } else if (isOver(mouseX, mouseY, paneLeft(), buttonY(), paneWidth(), 16)) {
            click();
            if (active.done()) {
                finish(Talk.Action.TURN_IN, 0);
            } else if (dropping) {
                finish(Talk.Action.DROP, 0);
            } else {
                dropping = true;
            }
        }
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.TAG_HOVER.get(), 1.1f, 0.4f));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
