package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.render.WaterMesh;
import com.illia.bellwardens.client.shader.ScreenEffects;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.network.ExpanseOpenPayload;
import com.illia.bellwardens.technique.Attunement;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Відкриття обширу: камера облітає господаря, а літери назви з'являються так, як личить ладу: на ланцюгах, у вікнах, на гончарному крузі, вишиті, проштемпельовані, заведені ключем чи налиті медом. */
public final class ExpanseCinematic {
    private static final float TITLE_SECONDS = 4.2f;
    private static final float CAMERA_MS = Expanse.UNFOLD_TICKS * 50f;
    private static final float LETTER_DELAY = 0.07f;

    private static Attunement attunement;
    private static long titleStart;

    private static long cameraStart;
    private static CameraType previousCamera;
    private static ClientLevel cameraLevel;

    private ExpanseCinematic() {}

    public static void play(ExpanseOpenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        attunement = payload.attunement();
        titleStart = Util.getMillis();
        ScreenEffects.ring(1, attunement.color());
        if (minecraft.player != null && payload.openerId() == minecraft.player.getId() && ClientConfig.CINEMATIC_CAMERA.get()
                && previousCamera == null) {
            previousCamera = minecraft.options.getCameraType();
            cameraLevel = minecraft.level;
            cameraStart = titleStart;
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static boolean isTitleShown() {
        return attunement != null;
    }

    /** Повертає звичайну камеру, коли обліт завершено або світ змінився. */
    public static void tick(Minecraft minecraft) {
        if (previousCamera != null && (cameraProgress() >= 1 || minecraft.level != cameraLevel)) {
            minecraft.options.setCameraType(previousCamera);
            previousCamera = null;
            cameraLevel = null;
        }
    }

    private static float cameraProgress() {
        return (Util.getMillis() - cameraStart) / CAMERA_MS;
    }

    public static void turnCamera(ViewportEvent.ComputeCameraAngles event) {
        if (previousCamera != null) {
            float t = ease(Mth.clamp(cameraProgress(), 0, 1));
            event.setYaw(event.getYaw() + Mth.lerp(t, 215, 150));
            event.setPitch(Mth.lerp(t, 4, 22));
        }
    }

    public static void moveCamera(CalculateDetachedCameraDistanceEvent event) {
        if (previousCamera != null) {
            event.setDistance(Mth.lerp(ease(Mth.clamp(cameraProgress(), 0, 1)), 2.2f, 7.5f));
        }
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    // --- Напис ---

    public static void renderTitle(GuiGraphics graphics, DeltaTracker delta) {
        renderTitle(graphics);
    }

    public static void renderTitle(GuiGraphics graphics) {
        if (attunement == null) {
            return;
        }
        float time = (Util.getMillis() - titleStart) / 1000f;
        if (time >= TITLE_SECONDS) {
            attunement = null;
            return;
        }
        Font font = Minecraft.getInstance().font;
        String name = attunement.expanseName().getString();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float scale = Math.min(3.2f, (width - 40f) / font.width(name));
        float baseline = height * 0.27f;
        float fade = Mth.clamp(Math.min(time * 3, (TITLE_SECONDS - time) * 2), 0, 1);

        // Смуга темної води, у яку опускаються літери.
        int band = (int) (baseline + 5 * scale);
        graphics.fillGradient(0, band - 34, width, band, Shapes.alpha(0x061518, 0), Shapes.alpha(0x061518, 0.75f * fade));
        graphics.fillGradient(0, band, width, band + 34, Shapes.alpha(0x061518, 0.75f * fade), Shapes.alpha(0x061518, 0));
        float surface = band + 1.5f * Mth.sin(time * 2);
        Shapes.line(graphics, 0, surface + 8, width, surface + 8, 1, Shapes.alpha(attunement.color(), 0.7f * fade));

        float x = (width - font.width(name) * scale) / 2;
        for (int i = 0; i < name.length(); i++) {
            String letter = name.substring(i, i + 1);
            float letterWidth = font.width(letter) * scale;
            if (!letter.isBlank()) {
                float middle = x + letterWidth / 2;
                switch (attunement) {
                    case GLASS -> renderWindowLetter(graphics, font, letter, i, middle, letterWidth, baseline, scale, time, fade);
                    case CLAY -> renderClayLetter(graphics, font, letter, i, middle, baseline, scale, time, fade);
                    case KNOT -> renderStitchedLetter(graphics, font, letter, i, middle, letterWidth, baseline, scale, time, fade);
                    case POST -> renderStampedLetter(graphics, font, letter, i, middle, baseline, scale, time, fade);
                    case CLOCK -> renderClockLetter(graphics, font, letter, i, middle, baseline, scale, time, fade);
                    case HIVE -> renderHoneyLetter(graphics, font, letter, i, middle, baseline, scale, time, fade);
                    case RIME -> renderFrostLetter(graphics, font, letter, i, middle, baseline, scale, time, fade);
                    case RUST -> renderRustLetter(graphics, font, letter, i, middle, baseline, scale, time, fade);
                    default -> renderLetter(graphics, font, letter, i, middle, baseline, scale, time, fade);
                }
            }
            x += letterWidth;
        }
        if (time > 1 && fade > 0.1f) {
            Component line = Component.translatable("expanse.bellwardens.opened");
            graphics.drawCenteredString(font, line, width / 2, band + 16, Shapes.alpha(0xBFD8CC, fade * Mth.clamp(time - 1, 0.1f, 1)));
        }
    }

    /** Літера падає, хитається на ланцюгу й заспокоюється. Наприкінці ланцюги тягнуть усі літери вгору. */
    private static void renderLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float baseline,
                                     float scale, float time, float fade) {
        float own = time - 0.15f - index * LETTER_DELAY;
        if (own <= 0) {
            return;
        }
        float drop = own < 0.45f ? (own / 0.45f) * (own / 0.45f) : 1 + 0.08f * Mth.sin((own - 0.45f) * 16) * (float) Math.exp(-(own - 0.45f) * 5);
        float leave = Mth.clamp((time - (TITLE_SECONDS - 0.55f) - index * 0.015f) / 0.5f, 0, 1);
        float y = baseline * (drop - leave * leave * 1.5f);
        float swing = 7 * Mth.sin(own * 3.1f + index) * (float) Math.exp(-own * 1.1f);
        graphics.pose().pushPose();
        graphics.pose().translate(x, 0, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(swing));
        // Ланки ланцюга через одну коротші.
        for (float link = y - 4 * scale - 7; link > -8; link -= 6) {
            Shapes.line(graphics, 0, link, 0, link + 4, 1.4f, Shapes.alpha(0x86BEA8, 0.8f * fade));
        }
        graphics.pose().translate(0, y, 0);
        graphics.pose().scale(scale, scale, 1);
        if (fade > 0.05f) {
            int glow = own < 0.8f ? 0xFFF1D0 : 0xF0C98A;
            graphics.drawString(font, letter, -font.width(letter) / 2f, -4, Shapes.alpha(glow, fade), true);
        }
        graphics.pose().popPose();
    }

    /** Літера за шибкою: спершу темне вікно, потім хтось запалює в ньому світло. */
    private static void renderWindowLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float width,
                                           float baseline, float scale, float time, float fade) {
        // Вікна загоряються врозкид.
        float own = time - 0.2f - ((index * 5) % 7) * 0.14f;
        float lit = Mth.clamp(own * 4, 0, 1) * (own > 0.1f && own < 0.3f ? 0.55f : 1);
        int left = Math.round(x - width / 2 - 1);
        int right = Math.round(x + width / 2 + 1);
        int top = Math.round(baseline - 6.5f * scale);
        int bottom = Math.round(baseline + 5.5f * scale);
        graphics.fill(left, top, right, bottom, Shapes.alpha(0x86BEA8, 0.8f * fade));
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, Shapes.alpha(0x10182A, fade));
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, Shapes.alpha(0xF0B04E, 0.35f * lit * fade));
        drawLetter(graphics, font, letter, x, baseline, scale, 1, Shapes.alpha(lit > 0.9f ? 0xFFF1D0 : 0x4E6A78, Math.max(0.06f, fade)));
        graphics.fill(left, Math.round(baseline - 0.8f * scale), right, Math.round(baseline - 0.8f * scale) + 1, Shapes.alpha(0x86BEA8, 0.45f * fade));
    }

    /** Літера росте на крузі: крутиться й тягнеться вгору, а тоді застигає рудою черепицею. */
    private static void renderClayLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float baseline,
                                         float scale, float time, float fade) {
        float own = time - 0.15f - index * LETTER_DELAY;
        if (own <= 0) {
            return;
        }
        float grown = Mth.clamp(own / 0.9f, 0, 1);
        float turn = Mth.cos((1 - ease(grown)) * Mth.TWO_PI * 1.5f);
        float height = 0.25f + 0.75f * ease(grown);
        float baked = Mth.clamp((own - 1) / 0.6f, 0, 1);
        int color = WaterMesh.mix(0x9A8778, 0xF0A070, baked);
        graphics.pose().pushPose();
        graphics.pose().translate(0, baseline + 4 * scale, 0);
        graphics.pose().scale(1, height, 1);
        graphics.pose().translate(0, -baseline - 4 * scale, 0);
        drawLetter(graphics, font, letter, x, baseline, scale, Math.max(0.12f, Math.abs(turn)), Shapes.alpha(color, Math.max(0.06f, fade)));
        graphics.pose().popPose();
    }

    /** Літеру вишивають: голка веде червону нитку зліва направо, а позаду лишаються хрестики. */
    private static void renderStitchedLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float width,
                                             float baseline, float scale, float time, float fade) {
        float own = Mth.clamp((time - 0.15f - index * LETTER_DELAY) / 0.35f, 0, 1);
        if (own <= 0) {
            return;
        }
        float left = x - width / 2;
        float under = baseline + 5.5f * scale;
        int thread = Shapes.alpha(0xD0606A, 0.95f * fade);
        for (float stitch = 0; stitch < width * own; stitch += 5) {
            Shapes.line(graphics, left + stitch, under - 2, left + stitch + 4, under + 2, 1.2f, thread);
            Shapes.line(graphics, left + stitch, under + 2, left + stitch + 4, under - 2, 1.2f, thread);
        }
        if (own < 1) {
            // Голка з ниткою попереду шва.
            Shapes.line(graphics, left + width * own, under, left + width * own + 7, under - 9, 1.4f, Shapes.alpha(0xE8F0EC, fade));
        }
        int clip = Math.round(left + width * own) + 1;
        graphics.enableScissor(0, 0, clip, graphics.guiHeight());
        drawLetter(graphics, font, letter, x, baseline, scale, 1, Shapes.alpha(0xF6E3C8, Math.max(0.06f, fade)));
        graphics.disableScissor();
    }

    /** Літеру б'ють штемпелем: вона падає з висоти, і навколо лишається слід від чорнила. */
    private static void renderStampedLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float baseline,
                                            float scale, float time, float fade) {
        float own = time - 0.15f - index * LETTER_DELAY * 1.6f;
        if (own <= 0) {
            return;
        }
        float fall = Mth.clamp(own / 0.14f, 0, 1);
        float size = scale * Mth.lerp(fall * fall, 2.4f, 1);
        graphics.pose().pushPose();
        graphics.pose().translate(x, baseline, 0);
        // Кожен відбиток трохи нерівний.
        graphics.pose().mulPose(Axis.ZP.rotationDegrees((index * 37 % 11 - 5) * 1.3f));
        graphics.pose().translate(-x, -baseline, 0);
        if (fall >= 1) {
            float spread = 6.5f * scale * (0.85f + 0.15f * Mth.clamp((own - 0.14f) * 6, 0, 1));
            int ink = Shapes.alpha(0x7C9CD8, 0.55f * fade);
            for (int i = 0; i < 16; i++) {
                float a = Mth.TWO_PI * i / 16;
                float b = Mth.TWO_PI * (i + 0.8f) / 16;
                Shapes.line(graphics, x + Mth.cos(a) * spread, baseline + Mth.sin(a) * spread,
                        x + Mth.cos(b) * spread, baseline + Mth.sin(b) * spread, 1, ink);
            }
        }
        drawLetter(graphics, font, letter, x, baseline, size, 1, Shapes.alpha(0xE6ECF8, Math.max(0.06f, fade * fall)));
        graphics.pose().popPose();
    }

    /** Літера сидить на стрілці: та робить оберт із цоканням, поки літера не стане рівно. */
    private static void renderClockLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float baseline,
                                          float scale, float time, float fade) {
        float own = time - 0.1f - index * LETTER_DELAY;
        if (own <= 0) {
            return;
        }
        // Дванадцять поштовхів по годині кожен, з легким відскоком наприкінці поштовху.
        float ticks = Math.min(12, own * 14);
        float step = Mth.frac(ticks);
        float hour = Math.min(12, Mth.floor(ticks) + Math.min(1, step * 3));
        float radius = 7f * scale;
        for (int mark = 0; mark < 12; mark++) {
            float a = Mth.TWO_PI * mark / 12;
            Shapes.line(graphics, x + Mth.sin(a) * radius * 0.86f, baseline - Mth.cos(a) * radius * 0.86f,
                    x + Mth.sin(a) * radius, baseline - Mth.cos(a) * radius, 1.2f, Shapes.alpha(0xC79A3A, (mark < hour ? 0.75f : 0.25f) * fade));
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, baseline, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(hour * 30));
        graphics.pose().translate(-x, -baseline, 0);
        drawLetter(graphics, font, letter, x, baseline, scale, 1, Shapes.alpha(hour >= 12 ? 0xFFE6B0 : 0xC79A3A, Math.max(0.06f, fade)));
        graphics.pose().popPose();
    }

    /** Літера у восковій чарунці, яку знизу догори наповнює мед. */
    private static void renderHoneyLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float baseline,
                                          float scale, float time, float fade) {
        float own = time - 0.1f - index * LETTER_DELAY;
        if (own <= 0) {
            return;
        }
        float radius = 6.4f * scale * Math.min(1, own * 5);
        for (int i = 0; i < 6; i++) {
            float a = (i + 0.5f) * Mth.TWO_PI / 6;
            float b = (i + 1.5f) * Mth.TWO_PI / 6;
            Shapes.line(graphics, x + Mth.cos(a) * radius, baseline + Mth.sin(a) * radius,
                    x + Mth.cos(b) * radius, baseline + Mth.sin(b) * radius, 1.6f, Shapes.alpha(0xF2B93C, 0.7f * fade));
        }
        drawLetter(graphics, font, letter, x, baseline, scale, 1, Shapes.alpha(0x7A5A2A, Math.max(0.06f, fade)));
        float level = ease(Mth.clamp((own - 0.2f) / 0.8f, 0, 1));
        int top = Math.round(baseline + 5 * scale - 10 * scale * level + Mth.sin(time * 6 + index));
        graphics.enableScissor(0, top, graphics.guiWidth(), graphics.guiHeight());
        drawLetter(graphics, font, letter, x, baseline, scale, 1, Shapes.alpha(0xFFD666, Math.max(0.06f, fade)));
        graphics.disableScissor();
    }

    /** Літера проступає на замерзлій шибці: з її середини ростуть шість морозних променів із гілочками. */
    private static void renderFrostLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float baseline,
                                          float scale, float time, float fade) {
        float own = time - 0.1f - index * LETTER_DELAY;
        if (own <= 0) {
            return;
        }
        float grown = ease(Mth.clamp(own / 0.7f, 0, 1));
        float radius = 8.5f * scale * grown;
        int frost = Shapes.alpha(0x9CD0EC, 0.5f * fade);
        for (int ray = 0; ray < 6; ray++) {
            float a = ray * Mth.TWO_PI / 6 + index * 0.35f;
            Shapes.line(graphics, x, baseline, x + Mth.cos(a) * radius, baseline + Mth.sin(a) * radius, 1.1f, frost);
            for (int side = -1; side <= 1; side += 2) {
                float b = a + side * 0.9f;
                float fromX = x + Mth.cos(a) * radius * 0.6f;
                float fromY = baseline + Mth.sin(a) * radius * 0.6f;
                Shapes.line(graphics, fromX, fromY, fromX + Mth.cos(b) * radius * 0.3f, fromY + Mth.sin(b) * radius * 0.3f, 1, frost);
            }
        }
        float shown = Mth.clamp((own - 0.25f) / 0.6f, 0, 1);
        drawLetter(graphics, font, letter, x, baseline, scale, 1, Shapes.alpha(0xE8F6FF, Math.max(0.06f, fade * shown)));
    }

    /** Сталева літера падає на місце з дрожем, а тоді згори донизу її вкриває іржа. */
    private static void renderRustLetter(GuiGraphics graphics, Font font, String letter, int index, float x, float baseline,
                                         float scale, float time, float fade) {
        float own = time - 0.1f - index * LETTER_DELAY;
        if (own <= 0) {
            return;
        }
        float drop = Math.min(1, own / 0.22f);
        float shake = own > 0.22f ? Mth.sin(own * 70) * 2.5f * (float) Math.exp(-(own - 0.22f) * 9) : 0;
        float y = baseline * drop * drop + shake;
        drawLetter(graphics, font, letter, x, y, scale, 1, Shapes.alpha(0xC8CCD0, Math.max(0.06f, fade)));
        float eaten = Mth.clamp((own - 0.6f) / 1.1f, 0, 1);
        if (eaten > 0) {
            // Край іржі нерівний: у кожної літери свій темп.
            int bottom = Math.round(baseline - 5 * scale + 10 * scale * Math.min(1, eaten * (1 + 0.3f * (index * 3 % 4))));
            graphics.enableScissor(0, 0, graphics.guiWidth(), bottom);
            drawLetter(graphics, font, letter, x, y, scale, 1, Shapes.alpha(0xE07A38, Math.max(0.06f, fade)));
            graphics.disableScissor();
        }
    }

    private static void drawLetter(GuiGraphics graphics, Font font, String letter, float x, float y, float scale, float squeeze, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale * squeeze, scale, 1);
        graphics.drawString(font, letter, -font.width(letter) / 2f, -4, color, true);
        graphics.pose().popPose();
    }
}
