package com.illia.bellwardens.client.combat;

import com.illia.bellwardens.client.anim.HandGestures;
import com.illia.bellwardens.client.shader.ScreenEffects;
import com.illia.bellwardens.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Камера слухає разом із гравцем: під час довгого жесту поле зору звужується, а коли силу відпущено, на мить розкривається. */
public final class CameraFocus {
    private static final float NARROW = 0.13f;
    private static final float WIDE = 0.09f;

    private static float focus;
    private static float before;
    private static float release;
    private static float releaseBefore;
    private static boolean charging;

    private CameraFocus() {}

    public static void tick() {
        float progress = HandGestures.ownProgress(0);
        before = focus;
        releaseBefore = release;
        release = release < 0.01f ? 0 : release * 0.72f;
        if (progress >= 0) {
            focus = Mth.lerp(0.35f, focus, progress);
            charging = true;
        } else {
            if (charging && HandGestures.isReleased()) {
                release = focus;
                // Що довше збирали силу, то ширше коло від неї.
                if (focus > 0.5f) {
                    ScreenEffects.ring(0.5f * focus, HandGestures.color(Minecraft.getInstance().player));
                }
            }
            charging = false;
            focus = focus < 0.01f ? 0 : focus * 0.5f;
        }
    }

    public static void clear() {
        focus = before = release = releaseBefore = 0;
        charging = false;
    }

    public static void apply(ViewportEvent.ComputeFov event) {
        if (!ClientConfig.CAMERA_FOCUS.get()) {
            return;
        }
        float partialTick = (float) event.getPartialTick();
        float change = WIDE * Mth.lerp(partialTick, releaseBefore, release) - NARROW * Mth.lerp(partialTick, before, focus);
        // Повзунок гри «Ефекти поля зору» діє й тут.
        event.setFOV(event.getFOV() * (1 + change * Minecraft.getInstance().options.fovEffectScale().get()));
    }
}
