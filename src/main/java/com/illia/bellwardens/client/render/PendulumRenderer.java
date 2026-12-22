package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.PendulumEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Маятник: дерев'яна рама з мідною віссю, стрижень і важкий латунний диск. */
final class PendulumRenderer extends EntityRenderer<PendulumEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/brass.png");
    private static final float DEPTH = 1.15f;
    private static final float[] BOB = {0, 0.62f, 0.8f, 0.86f, 0.8f, 0.62f, 0};

    PendulumRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PendulumEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        float grown = Mth.clamp(time / 8, 0, 1);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.scale(1, grown * (2 - grown), 1);
        VertexConsumer wood = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.WOOD));
        PoseStack.Pose pose = poseStack.last();
        for (int end = -1; end <= 1; end += 2) {
            float z = end * DEPTH;
            Meshes.box(wood, pose, -0.13f, 0, z - 0.13f, 0.13f, PendulumEntity.PIVOT + 0.3f, z + 0.13f, 0xFFC09A78, light);
            Meshes.box(wood, pose, -1.1f, 0, z - 0.17f, 1.1f, 0.24f, z + 0.17f, 0xFF9C7A5C, light);
        }
        VertexConsumer brass = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Meshes.box(brass, pose, -0.1f, PendulumEntity.PIVOT - 0.1f, -DEPTH - 0.25f, 0.1f, PendulumEntity.PIVOT + 0.1f, DEPTH + 0.25f, -1, light);
        poseStack.translate(0, PendulumEntity.PIVOT, 0);
        poseStack.mulPose(Axis.ZP.rotation(-PendulumEntity.angle(time)));
        Meshes.box(brass, poseStack.last(), -0.06f, -PendulumEntity.ROD, -0.06f, 0.06f, 0, 0.06f, -1, light);
        poseStack.translate(0, -PendulumEntity.ROD, 0);
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        poseStack.translate(0, -0.2f, 0);
        Meshes.lathe(brass, poseStack.last(), BOB, 0.4f, light);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(PendulumEntity entity) {
        return TEXTURE;
    }
}
