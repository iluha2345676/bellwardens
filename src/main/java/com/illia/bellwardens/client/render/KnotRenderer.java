package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.KnotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Вузол: клубок посередині й натягнуті мотузки до кожного зв'язаного. */
final class KnotRenderer extends EntityRenderer<KnotEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/rope.png");
    KnotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(KnotEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        VertexConsumer buffer = buffers.getBuffer(RopeMesh.TYPE);
        float time = entity.tickCount + partialTick;
        float size = 0.2f + 0.25f * Math.min(1, time / KnotEntity.GATHER_TICKS);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 6));
        for (int i = 0; i < 4; i++) {
            RopeMesh.loop(buffer, poseStack.last(), size, 0, 0.07f, light);
            poseStack.mulPose(Axis.XP.rotationDegrees(47));
            poseStack.mulPose(Axis.ZP.rotationDegrees(61));
        }
        poseStack.popPose();
        for (LivingEntity target : entity.bound()) {
            Vec3 body = target.getPosition(partialTick).subtract(entity.getPosition(partialTick)).add(0, target.getBbHeight() * 0.55, 0);
            RopeMesh.draw(buffer, poseStack.last(), Vec3.ZERO, body, 0.02, 0.05f, light);
            poseStack.pushPose();
            poseStack.translate(body.x, body.y, body.z);
            for (int i = -1; i <= 1; i++) {
                RopeMesh.loop(buffer, poseStack.last(), target.getBbWidth() * 0.62f, i * 0.15f, 0.05f, light);
            }
            poseStack.popPose();
        }
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(KnotEntity entity) {
        return TEXTURE;
    }
}
