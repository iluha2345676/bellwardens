package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.LassoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Аркан: петля, що крутиться в польоті або стискає ворога, і мотузка до руки вузляра. */
final class LassoRenderer extends EntityRenderer<LassoEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/rope.png");
    LassoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LassoEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        VertexConsumer buffer = buffers.getBuffer(RopeMesh.TYPE);
        LivingEntity caught = entity.caught();
        Vec3 loop = Vec3.ZERO;
        poseStack.pushPose();
        if (caught == null) {
            poseStack.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 38));
            poseStack.mulPose(Axis.XP.rotationDegrees(14));
            RopeMesh.loop(buffer, poseStack.last(), 0.6f, 0, 0.045f, light);
        } else {
            loop = caught.getPosition(partialTick).subtract(entity.getPosition(partialTick)).add(0, caught.getBbHeight() * 0.55, 0);
            poseStack.translate(loop.x, loop.y, loop.z);
            // Три витки навколо тулуба.
            for (int i = -1; i <= 1; i++) {
                RopeMesh.loop(buffer, poseStack.last(), caught.getBbWidth() * 0.62f, i * 0.11f, 0.045f, light);
            }
        }
        poseStack.popPose();
        Entity holder = entity.holder();
        if (holder != null) {
            Vec3 hand = RopeMesh.hand(holder, partialTick).subtract(entity.getPosition(partialTick));
            double slack = caught == null ? 0.3 : Math.max(0.05, 0.6 - hand.subtract(loop).length() * 0.06);
            RopeMesh.draw(buffer, poseStack.last(), loop, hand, slack, 0.04f, light);
        }
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LassoEntity entity) {
        return TEXTURE;
    }
}
