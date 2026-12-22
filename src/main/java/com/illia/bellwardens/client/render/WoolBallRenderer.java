package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.WoolBallEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** Клубок вовни: три навскіс намотані кільця, що крутяться в польоті. */
final class WoolBallRenderer extends EntityRenderer<WoolBallEntity> {
    private static final ResourceLocation WOOL = ResourceLocation.withDefaultNamespace("textures/block/white_wool.png");

    WoolBallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(WoolBallEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, 0.25f, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(time * 28));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(WOOL));
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.of(new Vector3f(1, i, 0.5f).normalize()).rotationDegrees(45 * i));
            Meshes.box(buffer, poseStack.last(), -0.21f, -0.21f, -0.21f, 0.21f, 0.21f, 0.21f, i % 2 == 0 ? 0xFFF6F0E2 : 0xFFDDD3BE, light);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WoolBallEntity entity) {
        return WOOL;
    }
}
