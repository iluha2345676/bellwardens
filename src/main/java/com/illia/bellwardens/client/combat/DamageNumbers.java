package com.illia.bellwardens.client.combat;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.network.DamageNumberPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Числа шкоди, що вилітають із цілі дугою. Удар у такт дає більше бурштинове число, здібність патинове. */
public final class DamageNumbers {
    private static final float LIFE = 1.1f;
    private static final int LIMIT = 40;

    private record Number(Vec3 from, float sideways, String text, DamageNumberPayload.Kind kind, long start) {
        float age() {
            return (Util.getMillis() - start) / 1000f;
        }
    }

    private static final List<Number> NUMBERS = new ArrayList<>();

    private DamageNumbers() {}

    public static void add(DamageNumberPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientCombat.noteFight();
        Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(payload.entityId());
        if (entity == null || !ClientConfig.DAMAGE_NUMBERS.get()) {
            return;
        }
        if (NUMBERS.size() >= LIMIT) {
            NUMBERS.removeFirst();
        }
        float amount = payload.amount();
        String text = amount >= 10 || amount == Math.round(amount) ? String.valueOf(Math.round(amount))
                : String.format(Locale.ROOT, "%.1f", amount);
        float sideways = (minecraft.level.random.nextFloat() - 0.5f) * 1.6f;
        NUMBERS.add(new Number(entity.position().add(0, entity.getBbHeight() * 0.85, 0), sideways, text, payload.kind(), Util.getMillis()));
    }

    public static void clear() {
        NUMBERS.clear();
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || NUMBERS.isEmpty()) {
            return;
        }
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        NUMBERS.removeIf(number -> number.age() >= LIFE);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Number number : NUMBERS) {
            renderNumber(event, buffers, number);
        }
        // Режим SEE_THROUGH сам перевірку глибини не вимикає, а числа мають бути видні й поверх цілі.
        RenderSystem.disableDepthTest();
        buffers.endBatch();
        RenderSystem.enableDepthTest();
    }

    private static void renderNumber(RenderLevelStageEvent event, MultiBufferSource buffers, Number number) {
        Font font = Minecraft.getInstance().font;
        float age = number.age();
        boolean beat = number.kind == DamageNumberPayload.Kind.BEAT;
        // Число з'являється завеликим і одразу стискається до свого розміру.
        float pop = 1 + 0.9f * Mth.clamp(1 - age / 0.14f, 0, 1);
        float scale = 0.025f * (beat ? 1.7f : 1.15f) * pop;
        float fade = Mth.clamp((LIFE - age) / 0.35f, 0.05f, 1);
        int color = switch (number.kind) {
            case PLAIN -> 0xF4EFE2;
            case ABILITY -> 0x8FE0D8;
            case BEAT -> 0xFFC861;
        };
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(number.from.x - camera.x, number.from.y - camera.y + 1.7f * age - 1.6f * age * age, number.from.z - camera.z);
        poseStack.mulPose(event.getCamera().rotation());
        poseStack.translate(number.sideways * age, 0, 0);
        poseStack.scale(scale, -scale, scale);
        float x = -font.width(number.text) / 2f;
        // Темний відбиток знизу робить число читабельним і на снігу, і на небі.
        font.drawInBatch(number.text, x + 1, 1, Shapes.alpha(0x14100A, fade * 0.8f), false, poseStack.last().pose(), buffers,
                Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
        poseStack.translate(0, 0, 0.03f);
        font.drawInBatch(number.text, x, 0, Shapes.alpha(color, fade), false, poseStack.last().pose(), buffers,
                Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }
}
