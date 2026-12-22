package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Малює мале коло: берестяна стрічка з насічками обертається навколо гравця, друга лежить на землі. */
final class SmallCircleRenderer extends EntityRenderer<SmallCircleEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/small_circle.png");
    private static final int SEGMENTS = 36;

    SmallCircleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SmallCircleEntity circle, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float age = circle.tickCount + partialTick;
        float open = Mth.clamp(age / 8, 0, 1);
        open = 1 - (1 - open) * (1 - open);
        float radius = SmallCircleEntity.RADIUS * open;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        poseStack.pushPose();
        poseStack.translate(0, 0.06f, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-age * 0.8f));
        band(buffer, poseStack.last(), radius * 0.86f, radius, 0, 0, 0.9f);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 2.2f));
        float lift = 0.25f + 0.08f * Mth.sin(age * 0.1f);
        band(buffer, poseStack.last(), radius, radius, lift, lift + 0.42f * open, 0.8f);
        poseStack.popPose();
        super.render(circle, yaw, partialTick, poseStack, buffers, light);
    }

    /** Смуга між двома колами: лежить, якщо висоти рівні, і стоїть, якщо рівні радіуси. */
    private static void band(VertexConsumer buffer, PoseStack.Pose pose, float r1, float r2, float y1, float y2, float alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float u1 = i * 4f / SEGMENTS;
            float u2 = (i + 1) * 4f / SEGMENTS;
            WaterMesh.vertex(buffer, pose, Mth.cos(a) * r1, y1, Mth.sin(a) * r1, u1, 1, 0xFFFFFF, alpha);
            WaterMesh.vertex(buffer, pose, Mth.cos(b) * r1, y1, Mth.sin(b) * r1, u2, 1, 0xFFFFFF, alpha);
            WaterMesh.vertex(buffer, pose, Mth.cos(b) * r2, y2, Mth.sin(b) * r2, u2, 0, 0xFFFFFF, alpha);
            WaterMesh.vertex(buffer, pose, Mth.cos(a) * r2, y2, Mth.sin(a) * r2, u1, 0, 0xFFFFFF, alpha);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SmallCircleEntity entity) {
        return TEXTURE;
    }
}
