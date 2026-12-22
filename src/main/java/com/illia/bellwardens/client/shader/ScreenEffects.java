package com.illia.bellwardens.client.shader;

import com.illia.bellwardens.client.zone.ClientZone;
import com.illia.bellwardens.combat.Strike;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.network.BeatPayload;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Збирає все, від чого картинка на екрані дзвенить, двоїться чи тягнеться, і малює це одним шейдером перед інтерфейсом. */
public final class ScreenEffects {
    private static final int RINGS = 3;
    private static final int AMBER = 0xF0B04E;
    private static final int PATINA = 0x6FD0B0;
    private static final float FRAIL_FROM = 0.35f;

    /** Коло, що розходиться від середини екрана. */
    private record Ring(long bornAt, float strength, int color) {
        float age(long now) {
            return (now - bornAt) / 1000f;
        }

        float seconds() {
            return 0.55f + 0.35f * strength;
        }
    }

    private static final List<Ring> RING_LIST = new ArrayList<>();
    private static final float[] NOTHING = {0, 0, 0, 0};

    private static float detune;
    private static float detuneBefore;
    private static float rush;
    private static float rushBefore;
    private static float frailty;
    private static float frailtyBefore;
    private static float health = -1;
    private static RenderTarget copy;

    private ScreenEffects() {}

    // --- Події ---

    /** Коло звуку на весь екран: сила від 0 до 1. */
    public static void ring(float strength, int color) {
        if (RING_LIST.size() >= RINGS) {
            RING_LIST.removeFirst();
        }
        RING_LIST.add(new Ring(Util.getMillis(), Mth.clamp(strength, 0, 1), color));
    }

    /** Картинка розладнується: двоїться міддю й патиною, а тоді сходиться. */
    public static void detune(float strength) {
        detune = Math.min(1, detune + strength);
    }

    /** Ривок: краї екрана тягнуться за гравцем. */
    public static void rush(float strength) {
        rush = Math.min(1, rush + strength);
    }

    /** Удар у такт і передзвін. */
    public static void onBeat(BeatPayload beat) {
        if (beat.kind() == BeatPayload.Kind.HIT) {
            ring(0.4f + 0.1f * beat.peal(), AMBER);
        } else if (beat.kind() == BeatPayload.Kind.FULL) {
            ring(1, AMBER);
            detune(0.35f);
        }
    }

    /** Власний бойовий рух. */
    public static void onStrike(Strike strike) {
        switch (strike) {
            case DODGE -> rush(0.9f);
            case PARRY -> ring(0.55f, PATINA);
            case HAMMER -> ring(0.45f, 0xD98A4E);
            default -> { }
        }
    }

    public static void clear() {
        RING_LIST.clear();
        detune = detuneBefore = rush = rushBefore = frailty = frailtyBefore = 0;
        health = -1;
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        detuneBefore = detune;
        detune = detune < 0.02f ? 0 : detune * 0.8f;
        rushBefore = rush;
        rush = rush < 0.02f ? 0 : rush * 0.74f;
        float now = player.getHealth();
        // Щойно після входу чи переходу між світами справжнє здоров'я ще в дорозі, і різниця не означає удару.
        if (health > now && player.isAlive() && player.tickCount > 20) {
            // Дрібні подряпини картинку не чіпають, від шостої частини здоров'я вона вже дзвенить.
            float share = (health - now) / player.getMaxHealth();
            if (share > 0.08f) {
                detune(Math.min(1, share * 3));
            }
        }
        health = now;
        float share = now / player.getMaxHealth();
        float wanted = player.isAlive() && !player.isCreative() && !player.isSpectator() ? Mth.clamp((FRAIL_FROM - share) / FRAIL_FROM, 0, 1) : 0;
        frailtyBefore = frailty;
        frailty = Mth.lerp(0.12f, frailty, wanted);
        if (frailty < 0.005f && wanted == 0) {
            frailty = 0;
        }
        long time = Util.getMillis();
        RING_LIST.removeIf(ring -> ring.age(time) >= ring.seconds());
    }

    // --- Малювання ---

    /** Малює ефекти поверх світу й рук. Викликається до інтерфейсу, тож написи лишаються чіткими. */
    public static void render(GuiGraphics graphics, float partialTick) {
        float power = ClientConfig.SCREEN_EFFECTS.get().floatValue();
        int samples = ClientConfig.QUALITY.get().samples;
        ShaderInstance shader = ModShaders.screen();
        float hush = ClientZone.depth();
        float shake = Mth.lerp(partialTick, detuneBefore, detune);
        float pull = Mth.lerp(partialTick, rushBefore, rush);
        float weak = Mth.lerp(partialTick, frailtyBefore, frailty);
        if (shader == null || power <= 0 || samples == 0 || RING_LIST.isEmpty() && shake < 0.01f && pull < 0.01f && weak < 0.01f && hush < 0.01f) {
            return;
        }
        // Чутливим до мерехтіння людям картинка не двоїться й не пульсує.
        boolean calm = !ClientConfig.FLASHING.get();
        copyScreen(Minecraft.getInstance().getMainRenderTarget());
        RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        shader.safeGetUniform("Time").set(calm ? 0 : ModShaders.seconds());
        shader.safeGetUniform("Aspect").set((float) graphics.guiWidth() / graphics.guiHeight());
        shader.safeGetUniform("Detune").set(calm ? 0 : shake * power);
        shader.safeGetUniform("Rush").set(pull * power);
        shader.safeGetUniform("Frailty").set(weak * power);
        shader.safeGetUniform("Hush").set(hush * power);
        shader.safeGetUniform("Samples").set((float) samples);
        long now = Util.getMillis();
        for (int i = 0; i < RINGS; i++) {
            float[] shape = NOTHING;
            int color = AMBER;
            if (i < RING_LIST.size()) {
                Ring ring = RING_LIST.get(i);
                float way = Mth.clamp(ring.age(now) / ring.seconds(), 0, 1);
                float strength = ring.strength() * power * (1 - way) * (calm ? 0.4f : 1);
                shape = new float[]{1.15f * Mth.sin(way * Mth.HALF_PI), strength, 0.045f + 0.05f * way, 0};
                color = ring.color();
            }
            shader.safeGetUniform("Ring" + i).set(shape[0], shape[1], shape[2], shape[3]);
            shader.safeGetUniform("Tint" + i).set((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        }
        ModShaders.drawQuad(graphics, shader, 0, 0, graphics.guiWidth(), graphics.guiHeight());
    }

    /** Шейдер не може читати з тієї самої картинки, у яку пише, тож спершу її копіюють. */
    private static void copyScreen(RenderTarget main) {
        if (copy == null) {
            copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        } else if (copy.width != main.width || copy.height != main.height) {
            copy.resize(main.width, main.height, Minecraft.ON_OSX);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.bindWrite(false);
    }
}
