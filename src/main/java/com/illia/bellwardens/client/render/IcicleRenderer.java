package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.IcicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Бурулька: довге льодяне вістря донизу. */
final class IcicleRenderer extends EntityRenderer<IcicleEntity> {
    private static final ResourceLocation TEXTURE = Meshes.ICE;

    IcicleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(IcicleEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getId() * 37 % 90));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Meshes.spike(buffer, poseStack.last(), 0, 1.3f, 0, 0.2f, -1.4f, 0, 0, -1, Math.max(light, 0xF000A0));
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(IcicleEntity entity) {
        return TEXTURE;
    }
}
