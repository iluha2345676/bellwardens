package com.illia.bellwardens.client.gui.hud;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ScreenEffects;
import com.illia.bellwardens.data.Rank;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Повноекранна анімація нового рангу: удар дзвона, кола звуку, знаки й назва рангу. */
public final class RankUpOverlay {
    private static final float SECONDS = 4.5f;
    private static final int GLYPHS = 12;

    private static Rank rank;
    private static long startedAt;

    private RankUpOverlay() {}

    public static void play(Rank newRank) {
        rank = newRank;
        startedAt = Util.getMillis();
        ScreenEffects.ring(1, 0xF0B04E);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.RANK_UP.get(), 1f, 1f));
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (rank == null) {
            return;
        }
        float time = (Util.getMillis() - startedAt) / 1000f;
        if (time >= SECONDS) {
            rank = null;
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float cx = width / 2f;
        float cy = height * 0.42f;
        float fade = Mth.clamp(Math.min(time * 3, (SECONDS - time) * 1.4f), 0, 1);

        graphics.fill(0, 0, width, height, Shapes.alpha(0x061012, 0.55f * fade));
        for (int i = 0; i < 4; i++) {
            float age = time - i * 0.5f;
            if (age > 0 && age < 2.2f) {
                float radius = Mth.sqrt(age / 2.2f) * width * 0.55f;
                float alpha = (1 - age / 2.2f) * 0.7f;
                Shapes.ring(graphics, cx, cy, radius, radius + 2.5f, Shapes.alpha(i % 2 == 0 ? 0xF0B04E : 0x6FD0B0, alpha));
            }
        }

        // Знаки стають на коло один за одним.
        float circle = 58 + 6 * Mth.sin(time * 1.3f);
        for (int i = 0; i < GLYPHS; i++) {
            float appear = Mth.clamp((time - 0.3f - i * 0.08f) * 4, 0, 1) * fade;
            if (appear > 0.02f) {
                float angle = Mth.TWO_PI * i / GLYPHS + time * 0.25f;
                Shapes.notchGlyph(graphics, (int) (cx + Mth.cos(angle) * circle * 1.5f) - 4,
                        (int) (cy + Mth.sin(angle) * circle) - 5, i + rank.ordinal() * 20,
                        Shapes.alpha(0xF0C98A, appear * 0.8f));
            }
        }

        // Текст із майже нульовою прозорістю гра малює суцільним, тому починаємо з помітного значення.
        float textAlpha = Mth.clamp((time - 0.5f) * 2, 0, 1) * fade;
        if (textAlpha > 0.05f) {
            Component label = Component.translatable("message.bellwardens.rank_up");
            graphics.drawString(minecraft.font, label, (int) cx - minecraft.font.width(label) / 2, (int) cy - 26,
                    Shapes.alpha(0xBFD8CC, textAlpha));
            Component name = rank.displayName();
            float scale = 3 + 1.2f * (1 - Mth.clamp((time - 0.5f) * 3, 0, 1));
            graphics.pose().pushPose();
            graphics.pose().translate(cx, cy, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.drawString(minecraft.font, name, -minecraft.font.width(name) / 2, -4, Shapes.alpha(0xFFD990, textAlpha));
            graphics.pose().popPose();
        }
    }
}
