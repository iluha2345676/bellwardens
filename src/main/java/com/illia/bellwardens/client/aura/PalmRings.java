package com.illia.bellwardens.client.aura;

import com.illia.bellwardens.client.anim.HandGestures;
import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.config.ClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

/** Кола звуку навколо долонь під час жесту: туго стискаються, поки сила збирається, і розлітаються, коли її відпущено. */
public final class PalmRings {
    private static final int SEGMENTS = 18;
    /** Долоня в просторі руки моделі, у блоках. */
    private static final float PALM = 0.66f;

    private PalmRings() {}

    /** Малює кола навколо руки. Поза має стояти в плечі, вісь Y дивиться вздовж руки. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffers, float shift, float phase, int color, float time) {
        VertexConsumer light = buffers.getBuffer(RenderType.lightning());
        PoseStack.Pose pose = poseStack.last();
        boolean gathering = phase < 1;
        float fade = gathering ? Math.min(1, phase * 3) : Mth.clamp(2 - phase, 0, 1);
        for (int i = 0; i < 3; i++) {
            float radius = gathering ? Mth.lerp(phase, 0.42f - 0.05f * i, 0.17f + 0.02f * i) : 0.18f + (phase - 1) * (0.4f + 0.22f * i);
            float y = PALM - 0.09f * i * (gathering ? 1 : 2 - phase) + 0.02f * Mth.sin(time * 9 + i * 2);
            ring(light, pose, shift, y, radius, color, fade * fade * (0.75f - 0.18f * i));
        }
    }

    private static void ring(VertexConsumer light, PoseStack.Pose pose, float shift, float y, float radius, int color, float alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            for (int edge = -1; edge <= 1; edge += 2) {
                float out = radius + 0.02f * edge;
                // Обидва обходи, щоб коло було видно з усіх боків.
                point(light, pose, shift, y, a, radius, color, alpha);
                point(light, pose, shift, y, b, radius, color, alpha);
                point(light, pose, shift, y, b, out, color, 0);
                point(light, pose, shift, y, a, out, color, 0);
                point(light, pose, shift, y, a, out, color, 0);
                point(light, pose, shift, y, b, out, color, 0);
                point(light, pose, shift, y, b, radius, color, alpha);
                point(light, pose, shift, y, a, radius, color, alpha);
            }
        }
    }

    private static void point(VertexConsumer light, PoseStack.Pose pose, float shift, float y, float angle, float radius, int color, float alpha) {
        Meshes.glow(light, pose, shift + Mth.cos(angle) * radius, y, Mth.sin(angle) * radius, color, alpha);
    }

    /** Той самий ефект на моделі гравця, якого видно збоку. */
    public static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float phase = HandGestures.phase(player.getId(), partialTick);
            if (phase < 0 || player.isInvisible() || !ClientConfig.AURAS.get()) {
                return;
            }
            int color = HandGestures.color(player);
            for (int side = -1; side <= 1; side += 2) {
                ModelPart arm = side > 0 ? getParentModel().rightArm : getParentModel().leftArm;
                poseStack.pushPose();
                arm.translateAndRotate(poseStack);
                draw(poseStack, buffers, side * -0.0625f, phase, color, ageInTicks / 20);
                poseStack.popPose();
            }
        }
    }
}
