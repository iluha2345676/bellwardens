package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.construct.CapsuleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Капсула пневмопошти: мідний циліндр зі скляним віконцем, що обертається в польоті. */
final class CapsuleRenderer extends EntityRenderer<CapsuleEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/capsule.png");
    private static final float[] SHAPE = {0, 0.5f, 0.78f, 0.82f, 0.72f, 0.72f, 0.72f, 0.82f, 0.78f, 0.5f, 0};

    CapsuleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CapsuleEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.translate(0, 0.8f, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getViewYRot(partialTick)));
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        poseStack.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 30));
        poseStack.translate(0, -1.1f, 0);
        Meshes.lathe(buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), poseStack.last(), SHAPE, 2.2f, light);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CapsuleEntity entity) {
        return TEXTURE;
    }
}
