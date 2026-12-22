package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.ShardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Скалка: довгий ромб із двох схрещених граней, у польоті обертається навколо себе. */
final class ShardRenderer extends EntityRenderer<ShardEntity> {
    private static final float LENGTH = 0.42f;
    private static final float WIDTH = 0.09f;

    ShardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ShardEntity shard, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-shard.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(shard.getXRot()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(shard.isStuck() ? shard.getId() * 47 : (shard.tickCount + partialTick) * 40));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(Meshes.GLASS));
        for (int side = 0; side < 2; side++) {
            PoseStack.Pose pose = poseStack.last();
            WaterMesh.vertex(buffer, pose, 0, 0, LENGTH, 0.5f, 0, 0xF4FFFC, 0.95f);
            WaterMesh.vertex(buffer, pose, WIDTH, 0, -LENGTH * 0.2f, 1, 0.6f, 0xA9E6E0, 0.85f);
            WaterMesh.vertex(buffer, pose, 0, 0, -LENGTH, 0.5f, 1, 0x6FBFC4, 0.8f);
            WaterMesh.vertex(buffer, pose, -WIDTH, 0, -LENGTH * 0.2f, 0, 0.6f, 0xE2FFFA, 0.85f);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90));
        }
        poseStack.popPose();
        super.render(shard, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ShardEntity entity) {
        return Meshes.GLASS;
    }
}
