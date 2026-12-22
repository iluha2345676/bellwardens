package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.BeamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Балка: іржавий двотавр. Поки летить, його тримають два обірвані ланцюги. */
final class BeamRenderer extends EntityRenderer<BeamEntity> {
    private static final ResourceLocation TEXTURE = Meshes.RUSTED;
    private static final int PARTS = 7;

    BeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BeamEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        float left = Math.max(0, 1 - time / BeamEntity.FALL_TICKS);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.translate(0, BeamEntity.DROP * (1 - (1 - left) * (1 - left)), 0);
        poseStack.mulPose(Axis.ZP.rotationDegrees(9 * left));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (int part = 0; part < PARTS; part++) {
            float from = BeamEntity.HALF_LENGTH * (2f * part / PARTS - 1);
            float to = BeamEntity.HALF_LENGTH * (2f * (part + 1) / PARTS - 1);
            Meshes.box(buffer, poseStack.last(), from, 0, -BeamEntity.HALF_WIDTH, to, 0.2f, BeamEntity.HALF_WIDTH, -1, light);
            Meshes.box(buffer, poseStack.last(), from, 0.2f, -0.11f, to, BeamEntity.TALL - 0.2f, 0.11f, 0xFFD8D0C8, light);
            Meshes.box(buffer, poseStack.last(), from, BeamEntity.TALL - 0.2f, -BeamEntity.HALF_WIDTH, to, BeamEntity.TALL, BeamEntity.HALF_WIDTH, -1, light);
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BeamEntity entity) {
        return TEXTURE;
    }
}
