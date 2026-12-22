package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.MagnetEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Магніт: червона підкова зі світлими кінцями. У польоті крутиться, а коли застряг, тремтить і пускає дуги. */
final class MagnetRenderer extends EntityRenderer<MagnetEntity> {
    private static final ResourceLocation TEXTURE = Meshes.IRON;
    private static final int BEND = 7;
    private static final float ARC = 0.36f;
    private static final int RED = 0xFFD8453A;

    /** Силова лінія від одного полюса до другого. */
    private static void arc(VertexConsumer buffer, PoseStack.Pose pose, float height, float alpha) {
        for (int i = 0; i < 10; i++) {
            float a = Mth.PI * i / 10;
            float b = Mth.PI * (i + 1) / 10;
            for (int edge = 0; edge < 4; edge++) {
                float angle = edge == 0 || edge == 3 ? a : b;
                float thick = edge < 2 ? 0 : 0.05f;
                Meshes.glow(buffer, pose, Mth.cos(angle) * (ARC + thick), 0, 0.68f + Mth.sin(angle) * (height + thick), 0xFFC890, 0.6f * alpha);
            }
        }
    }

    MagnetRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MagnetEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, 0.4f, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        if (entity.isSettled()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90));
            poseStack.translate(0.02f * Mth.sin(time * 2.3f), 0.02f * Mth.cos(time * 1.9f), 0);
        } else {
            poseStack.mulPose(Axis.XP.rotationDegrees(time * 35));
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < BEND; i++) {
            // Дуга підкови: короткі бруски по півколу.
            float angle = Mth.PI * (i + 0.5f) / BEND;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(angle) * ARC, 0, -Mth.sin(angle) * ARC);
            poseStack.mulPose(Axis.YP.rotation(angle));
            Meshes.box(buffer, poseStack.last(), -0.13f, -0.13f, -0.14f, 0.13f, 0.13f, 0.14f, RED, light);
            poseStack.popPose();
        }
        for (int side = -1; side <= 1; side += 2) {
            Meshes.box(buffer, pose, side * ARC - 0.13f, -0.13f, 0, side * ARC + 0.13f, 0.13f, 0.4f, RED, light);
            Meshes.box(buffer, pose, side * ARC - 0.14f, -0.14f, 0.4f, side * ARC + 0.14f, 0.14f, 0.68f, 0xFFF4F0E8, light);
        }
        if (entity.isSettled()) {
            VertexConsumer glow = buffers.getBuffer(Meshes.LIGHT);
            for (int i = 0; i < 3; i++) {
                arc(glow, poseStack.last(), 0.35f + 0.55f * ((time * 0.05f + i / 3f) % 1), 1 - (time * 0.05f + i / 3f) % 1);
            }
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(MagnetEntity entity) {
        return TEXTURE;
    }
}
