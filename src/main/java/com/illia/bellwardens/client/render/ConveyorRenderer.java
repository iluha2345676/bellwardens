package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.ConveyorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Конвеєр: темна гумова стрічка з планками на роликах, а в кінці два зубчасті валки. */
final class ConveyorRenderer extends EntityRenderer<ConveyorEntity> {
    private static final ResourceLocation TEXTURE = Meshes.IRON;
    private static final int PARTS = 8;

    ConveyorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ConveyorEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        float grown = Mth.clamp(time / 8, 0.05f, 1);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        float length = ConveyorEntity.LENGTH * grown;
        float half = ConveyorEntity.HALF_WIDTH;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        for (int part = 0; part < PARTS; part++) {
            float from = length * part / PARTS;
            float to = length * (part + 1) / PARTS;
            Meshes.box(buffer, pose, -half, 0.02f, from, half, 0.12f, to, 0xFF4A4440, light);
            for (int side = -1; side <= 1; side += 2) {
                Meshes.box(buffer, pose, side * half - 0.1f, 0, from, side * half + 0.1f, 0.26f, to, 0xFFC8703C, light);
            }
        }
        // Планки біжать разом зі стрічкою.
        for (float z = time * ConveyorEntity.SPEED % 1; z < length - 0.2f; z++) {
            Meshes.box(buffer, pose, -half + 0.12f, 0.12f, z, half - 0.12f, 0.17f, z + 0.16f, 0xFFE0A850, light);
        }
        for (int roller = 0; roller < 2; roller++) {
            poseStack.pushPose();
            poseStack.translate(0, 0.35f + roller * 0.85f, length);
            poseStack.mulPose(Axis.XP.rotation(time * (roller == 0 ? 0.35f : -0.35f)));
            for (int tooth = 0; tooth < 4; tooth++) {
                poseStack.mulPose(Axis.XP.rotationDegrees(45));
                Meshes.box(buffer, poseStack.last(), -half, -0.34f, -0.13f, half, 0.34f, 0.13f, 0xFFB8ACA0, light);
            }
            poseStack.popPose();
        }
        for (int side = -1; side <= 1; side += 2) {
            Meshes.box(buffer, pose, side * (half + 0.12f) - 0.1f, 0, length - 0.25f, side * (half + 0.12f) + 0.1f, 1.7f, length + 0.25f, 0xFFC8703C, light);
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ConveyorEntity entity) {
        return TEXTURE;
    }
}
