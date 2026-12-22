package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.PaneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Шибка в мідній рамі. Текстура має кадри: від цілого скла до сітки тріщин. */
final class PaneRenderer extends EntityRenderer<PaneEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/pane.png");
    private static final float THICKNESS = 0.05f;

    PaneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PaneEntity pane, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float rise = Mth.clamp((pane.tickCount + partialTick) / 6, 0, 1);
        rise = 1 - (1 - rise) * (1 - rise);
        float half = PaneEntity.WIDTH / 2;
        float height = PaneEntity.HEIGHT * rise;
        float u = (float) Math.min(pane.cracks(), PaneEntity.STRENGTH - 1) / PaneEntity.STRENGTH;
        float frame = 1f / PaneEntity.STRENGTH;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-pane.getYRot()));
        PoseStack.Pose pose = poseStack.last();
        for (int side = -1; side <= 1; side += 2) {
            float z = side * THICKNESS;
            WaterMesh.vertex(buffer, pose, -half, 0, z, u, 1, 0xFFFFFF, 1);
            WaterMesh.vertex(buffer, pose, half, 0, z, u + frame, 1, 0xFFFFFF, 1);
            WaterMesh.vertex(buffer, pose, half, height, z, u + frame, 0, 0xFFFFFF, 1);
            WaterMesh.vertex(buffer, pose, -half, height, z, u, 0, 0xFFFFFF, 1);
        }
        poseStack.popPose();
        super.render(pane, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(PaneEntity entity) {
        return TEXTURE;
    }
}
