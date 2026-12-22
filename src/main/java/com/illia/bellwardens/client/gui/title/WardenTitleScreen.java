package com.illia.bellwardens.client.gui.title;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.ScreenParticles;
import com.illia.bellwardens.client.gui.ScreenTransition;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ClientConfig;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.gui.ModListScreen;

/** Головний екран моду: затоплене село під сяйвом, логотип зі збоєм і берестяні кнопки. */
public final class WardenTitleScreen extends Screen {
    private static final int LOGO_WIDTH = 288;
    private static final int LOGO_HEIGHT = 48;
    private static final float GLITCH_SECONDS = 0.35f;

    private final ScreenParticles particles = new ScreenParticles();
    private final List<BarkButton> buttons = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private float nextGlitch = ModShaders.seconds() + 2;

    public WardenTitleScreen() {
        super(Component.translatable("title.bellwardens.name"));
    }

    @Override
    public void added() {
        ScreenTransition.reveal();
    }

    @Override
    protected void init() {
        buttons.clear();
        int step = Math.min(29, (height - logoY() - LOGO_HEIGHT - 44) / 5);
        int y = logoY() + LOGO_HEIGHT + 24;
        tag(y, 0, "menu.singleplayer", () -> minecraft.setScreen(new SelectWorldScreen(this)));
        tag(y + step, 1, "menu.multiplayer", () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        tag(y + step * 2, 2, "menu.options", () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        tag(y + step * 3, 3, "fml.menu.mods", () -> minecraft.setScreen(new ModListScreen(this)));
        tag(y + step * 4, 4, "menu.quit", minecraft::stop);
    }

    private void tag(int y, int index, String key, Runnable action) {
        int x = Math.max(8, width / 12) + (index % 2) * 8;
        buttons.add(addRenderableWidget(new BarkButton(x, y, Component.translatable(key), index + 11, particles, action)));
    }

    private int logoY() {
        return Math.max(4, height / 16);
    }

    @Override
    public void tick() {
        particles.tick();
        buttons.forEach(BarkButton::tick);
        if (random.nextInt(4) < ClientConfig.QUALITY.get().particles) {
            particles.ambient(width, height);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ShaderInstance sky = ModShaders.titleSky();
        Window window = minecraft.getWindow();
        boolean low = ClientConfig.QUALITY.get() == ClientConfig.Quality.LOW;
        sky.safeGetUniform("Time").set(ModShaders.seconds());
        sky.safeGetUniform("Size").set((float) window.getWidth(), (float) window.getHeight());
        sky.safeGetUniform("Mouse").set((float) mouseX / width, (float) mouseY / height);
        sky.safeGetUniform("Pixel").set((float) Math.max(1, window.getGuiScale()));
        sky.safeGetUniform("Detail").set(low ? 0f : 1f);
        ModShaders.drawQuad(graphics, sky, 0, 0, width, height);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        particles.render(graphics, partialTick);
        renderLogo(graphics);
        graphics.drawString(font, "Minecraft " + SharedConstants.getCurrentVersion().getName() + " / NeoForge",
                4, height - 10, 0x9FB8AE);
        Component copyright = Component.translatable("title.credits");
        graphics.drawString(font, copyright, width - font.width(copyright) - 4, height - 10, 0x9FB8AE);
    }

    private void renderLogo(GuiGraphics graphics) {
        boolean ukrainian = minecraft.getLanguageManager().getSelected().equals("uk_ua");
        ResourceLocation texture = Bellwardens.id("textures/gui/title/" + (ukrainian ? "logo_uk" : "logo_en") + ".png");
        float now = ModShaders.seconds();
        if (now > nextGlitch + GLITCH_SECONDS || now < nextGlitch - 10) {
            nextGlitch = now + 4 + random.nextFloat() * 3;
        }
        boolean active = ClientConfig.FLASHING.get() && now >= nextGlitch;
        float glitch = active ? Mth.sin((now - nextGlitch) / GLITCH_SECONDS * Mth.PI) : 0;

        ShaderInstance shader = ModShaders.logo();
        shader.safeGetUniform("Time").set(now);
        shader.safeGetUniform("Glitch").set(glitch);
        RenderSystem.setShaderTexture(0, texture);
        float scale = Math.min(1.25f, (width - 16f) / LOGO_WIDTH);
        float logoWidth = LOGO_WIDTH * scale;
        float x = (width - logoWidth) / 2;
        ModShaders.drawQuad(graphics, shader, x, logoY(), logoWidth, LOGO_HEIGHT * scale);

        Component subtitle = Component.translatable("title.bellwardens.subtitle");
        graphics.drawString(font, subtitle, (width - font.width(subtitle)) / 2,
                (int) (logoY() + LOGO_HEIGHT * scale) - 2, 0xF0C98A);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
