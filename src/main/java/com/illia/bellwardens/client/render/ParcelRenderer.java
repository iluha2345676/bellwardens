package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.ParcelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Бандероль: пакунок у папері, перев'язаний шнурком. Важчаючи, роздувається й починає труситися. */
final class ParcelRenderer extends EntityRenderer<ParcelEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/parcel.png");

    ParcelRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ParcelEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        float weight = entity.weight(partialTick);
        float half = 0.3f + 0.22f * weight;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot() + (weight == 0 ? time * 18 : 3 * weight * Mth.sin(time * 1.9f))));
        poseStack.mulPose(Axis.ZP.rotationDegrees(4 * weight * weight * Mth.sin(time * 1.3f)));
        Meshes.box(buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), poseStack.last(),
                -half, 0, -half * 0.85f, half, half * 1.5f, half * 0.85f, -1, light);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ParcelEntity entity) {
        return TEXTURE;
    }
}
