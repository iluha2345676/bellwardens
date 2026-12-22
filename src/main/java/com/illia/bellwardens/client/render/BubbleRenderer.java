package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.BubbleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Видута куля: прозора, з яскравим обідком, завжди повернутим до гравця, і бурштиновим жаром знизу. */
final class BubbleRenderer extends EntityRenderer<BubbleEntity> {
    private static final int SEGMENTS = 28;

    BubbleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BubbleEntity bubble, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = bubble.tickCount + partialTick;
        float radius = bubble.size(partialTick) / 2;
        // Свіже скло ще гаряче й поступово холоне.
        int low = WaterMesh.mix(0xFF9A3C, 0x8FD6D2, Mth.clamp(time / 40, 0, 1));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(Meshes.GLASS));
        poseStack.pushPose();
        poseStack.translate(0, bubble.getBbHeight() / 2, 0);
        Meshes.glowSphere(buffer, poseStack.last(), radius, low, 0xE8FFFB, 0.38f, time);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            WaterMesh.vertex(buffer, pose, Mth.cos(a) * radius * 0.86f, Mth.sin(a) * radius * 0.86f, 0, 0, 0, low, 0);
            WaterMesh.vertex(buffer, pose, Mth.cos(b) * radius * 0.86f, Mth.sin(b) * radius * 0.86f, 0, 0, 0, low, 0);
            WaterMesh.vertex(buffer, pose, Mth.cos(b) * radius * 1.02f, Mth.sin(b) * radius * 1.02f, 0, 0, 0, 0xFFFFFF, 0.8f);
            WaterMesh.vertex(buffer, pose, Mth.cos(a) * radius * 1.02f, Mth.sin(a) * radius * 1.02f, 0, 0, 0, 0xFFFFFF, 0.8f);
        }
        poseStack.popPose();
        super.render(bubble, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BubbleEntity entity) {
        return Meshes.GLASS;
    }
}
