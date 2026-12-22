package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.EavesEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Стріха: двосхилий дерев'яний дах під снігом, з країв якого звисають бурульки. */
final class EavesRenderer extends EntityRenderer<EavesEntity> {
    private static final ResourceLocation TEXTURE = Meshes.WOOD;
    private static final float PITCH = 28;

    /** Два схили від гребеня вниз. Bottom і top задають товщину шару. */
    private static void slopes(PoseStack poseStack, VertexConsumer buffer, float bottom, float top, int color, int light) {
        float length = EavesEntity.HALF_LENGTH + 0.3f;
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(0, 0.5f, 0);
            poseStack.mulPose(Axis.XP.rotationDegrees(side * PITCH));
            // Довгий дах складено з відрізків, щоб дошки не розтягувалися.
            for (int part = 0; part < 6; part++) {
                float from = -length + length * 2 * part / 6;
                float near = side > 0 ? 0 : -EavesEntity.HALF_DEPTH - 0.3f;
                Meshes.box(buffer, poseStack.last(), from, bottom, near, from + length / 3, top, near + EavesEntity.HALF_DEPTH + 0.3f, color, light);
            }
            poseStack.popPose();
        }
    }

    EavesRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EavesEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        float grown = Mth.clamp(time / EavesEntity.GROW_TICKS, 0.02f, 1);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.scale(grown, 1, grown);
        slopes(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), 0, 0.14f, 0xFFB08A68, light);
        slopes(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.SNOW)), 0.14f, 0.28f, -1, light);
        VertexConsumer ice = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.ICE));
        for (int i = 0; i < EavesEntity.ICICLES; i++) {
            if (entity.isHanging(i)) {
                // Перед падінням бурулька тремтить.
                float shake = 0.02f * Mth.sin(time * 1.7f + i * 2);
                Meshes.spike(ice, poseStack.last(), EavesEntity.along(i) + shake, -0.35f, EavesEntity.across(i) * 1.9f, 0.17f,
                        -(0.9f + 0.18f * (i * 5 % 4)) * grown, 0, 0, -1, Math.max(light, 0xF000A0));
            }
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EavesEntity entity) {
        return TEXTURE;
    }
}
