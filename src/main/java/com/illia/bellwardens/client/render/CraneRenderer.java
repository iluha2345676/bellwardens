package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.CraneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Гак крана: ланцюг, блок і зігнутий сталевий гак. Над ланцюгом видно кінець стріли. */
final class CraneRenderer extends EntityRenderer<CraneEntity> {
    private static final ResourceLocation TEXTURE = Meshes.IRON;

    CraneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CraneEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        for (float y = 0.9f; y < CraneEntity.CHAIN; y += 0.34f) {
            // Ланки повернуто через одну.
            boolean flat = Math.round(y / 0.34f) % 2 == 0;
            Meshes.box(buffer, pose, flat ? -0.11f : -0.035f, y, flat ? -0.035f : -0.11f, flat ? 0.11f : 0.035f, y + 0.36f, flat ? 0.035f : 0.11f, 0xFF9A9088, light);
        }
        VertexConsumer rusted = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.RUSTED));
        Meshes.box(rusted, pose, -0.28f, 0.5f, -0.2f, 0.28f, 1, 0.2f, -1, light);
        for (int i = 0; i < 4; i++) {
            Meshes.box(rusted, pose, -0.3f, CraneEntity.CHAIN, -1 + i * 1.2f, 0.3f, CraneEntity.CHAIN + 0.5f, 0.2f + i * 1.2f, -1, light);
        }
        // Гак складено з брусків по дузі.
        VertexConsumer steel = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (int i = 0; i < 9; i++) {
            float angle = Mth.HALF_PI - i * 0.52f;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(angle) * 0.34f, 0.12f + Mth.sin(angle) * 0.34f, 0);
            poseStack.mulPose(Axis.ZP.rotation(angle));
            float thick = 0.11f - i * 0.008f;
            Meshes.box(steel, poseStack.last(), -thick, -0.11f, -thick, thick, 0.11f, thick, 0xFFD8D0C4, light);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CraneEntity entity) {
        return TEXTURE;
    }
}
