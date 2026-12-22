package com.illia.bellwardens.client.gui;

import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ClientConfig;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;

/** Перехід між екранами: коло темряви розходиться від центру, відкриває новий екран і розчиняється. */
public final class ScreenTransition {
    private static final long CLOSE_MS = 380;
    private static final long OPEN_MS = 480;

    private static Runnable pending;
    private static long startedAt;
    private static boolean opening;

    private ScreenTransition() {}

    /** Закриває екран темрявою, виконує дію й показує результат. */
    public static void run(Runnable action) {
        if (isClosing()) {
            return;
        }
        if (!ClientConfig.TRANSITIONS.get()) {
            action.run();
            return;
        }
        pending = action;
        opening = false;
        startedAt = Util.getMillis();
    }

    /** Лише друга половина переходу: новий екран проступає з темряви. */
    public static void reveal() {
        if (ClientConfig.TRANSITIONS.get()) {
            opening = true;
            startedAt = Util.getMillis();
        }
    }

    public static boolean isClosing() {
        return pending != null;
    }

    /** Дія виконується в тіку, а не посеред малювання кадру. */
    public static void tick() {
        if (pending != null && Util.getMillis() - startedAt >= CLOSE_MS) {
            Runnable action = pending;
            pending = null;
            reveal();
            action.run();
        }
    }

    public static void render(GuiGraphics graphics) {
        if (pending == null && !opening) {
            return;
        }
        ShaderInstance shader = ModShaders.iris();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float aspect = (float) width / height;
        float full = Mth.sqrt(aspect * aspect + 1) / 2 + 0.1f;
        float progress = (Util.getMillis() - startedAt) / (float) (opening ? OPEN_MS : CLOSE_MS);
        if (opening && progress >= 1) {
            opening = false;
            return;
        }
        progress = Mth.clamp(progress, 0, 1);
        float eased = opening ? progress * progress : 1 - (1 - progress) * (1 - progress);
        shader.safeGetUniform("Radius").set(eased * full);
        shader.safeGetUniform("Aspect").set(aspect);
        shader.safeGetUniform("Inverted").set(opening ? 1f : 0f);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 900);
        ModShaders.drawQuad(graphics, shader, 0, 0, width, height);
        graphics.pose().popPose();
    }
}
