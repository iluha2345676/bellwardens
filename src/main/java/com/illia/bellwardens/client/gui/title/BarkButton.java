package com.illia.bellwardens.client.gui.title;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.gui.ScreenParticles;
import com.illia.bellwardens.client.gui.ScreenTransition;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Кнопка головного екрана: берестяна бирка зі знаком. Під курсором займається, від натискання розлітається. */
final class BarkButton extends AbstractButton {
    static final int WIDTH = 180;
    static final int HEIGHT = 24;
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/gui/title/tag.png");

    private final Runnable action;
    private final ScreenParticles particles;
    private final int glyph;
    private float heat;
    private boolean wasActive;
    private boolean broken;

    BarkButton(int x, int y, Component label, int glyph, ScreenParticles particles, Runnable action) {
        super(x, y, WIDTH, HEIGHT, label);
        this.glyph = glyph;
        this.particles = particles;
        this.action = action;
    }

    void tick() {
        boolean lit = isHoveredOrFocused() && !broken;
        if (lit && !wasActive) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(ModSounds.TAG_HOVER.get(), 0.95f + (glyph % 5) * 0.06f, 0.35f));
        }
        wasActive = lit;
        heat = Mth.clamp(heat + (lit ? 0.2f : -0.12f), 0, 1);
        if (lit) {
            for (int i = 0; i < 2 * ClientConfig.QUALITY.get().particles; i++) {
                particles.flame(getX() + 4, getY() + 3, width - 8);
            }
        }
    }

    @Override
    public void onPress() {
        if (ScreenTransition.isClosing()) {
            return;
        }
        broken = ClientConfig.TRANSITIONS.get();
        particles.shatter(getX(), getY(), width, height, 24 * ClientConfig.QUALITY.get().particles);
        ScreenTransition.run(action);
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        sounds.play(SimpleSoundInstance.forUI(ModSounds.TAG_PRESS.get(), 1f, 0.7f));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (broken) {
            return;
        }
        graphics.pose().pushPose();
        // Бирка висить на кільці й трохи відхиляється, коли її торкаються.
        graphics.pose().translate(getX() + 6 * heat, getY(), 0);
        graphics.setColor(0.82f + 0.18f * heat, 0.84f + 0.10f * heat, 0.84f - 0.10f * heat, 0.82f + 0.18f * heat);
        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, 0, 0, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        graphics.setColor(1, 1, 1, 1);
        if (heat > 0) {
            graphics.fillGradient(4, 1, WIDTH - 3, HEIGHT - 1, Shapes.alpha(0xF0B04E, 0), Shapes.alpha(0xF0A030, 0.45f * heat));
        }
        int ink = heat > 0.5f ? 0xFF5A2408 : 0xFF2B2A24;
        Shapes.notchGlyph(graphics, 26, 6, glyph, ink);
        graphics.drawString(Minecraft.getInstance().font, getMessage(), 44, 8, ink, false);
        graphics.pose().popPose();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
