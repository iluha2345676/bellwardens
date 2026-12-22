package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.SwingRopeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Гойдалка: гак на блоці й линва до руки, що зникає, коли вузляр уже долетів. */
final class SwingRopeRenderer extends EntityRenderer<SwingRopeEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/rope.png");
    SwingRopeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SwingRopeEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        VertexConsumer buffer = buffers.getBuffer(RopeMesh.TYPE);
        RopeMesh.loop(buffer, poseStack.last(), 0.16f, 0, 0.06f, light);
        Entity holder = entity.holder();
        float time = entity.tickCount + partialTick;
        if (holder != null && time < SwingRopeEntity.VISIBLE_TICKS) {
            Vec3 hand = RopeMesh.hand(holder, partialTick).subtract(entity.getPosition(partialTick));
            RopeMesh.draw(buffer, poseStack.last(), Vec3.ZERO, hand, 0.05 + time * 0.03, 0.04f, light);
        }
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SwingRopeEntity entity) {
        return TEXTURE;
    }
}
