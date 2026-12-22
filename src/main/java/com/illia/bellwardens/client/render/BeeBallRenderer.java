package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.BeeBallEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Клубок рою: два десятки бджіл щільно кружляють довкола ворога. */
final class BeeBallRenderer extends EntityRenderer<BeeBallEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/bee.png");
    private static final int BEES = 20;

    private static void draw(VertexConsumer body, VertexConsumer wings, PoseStack poseStack, int index, float time, float width, float height) {
        float turn = time * (0.22f + 0.02f * (index % 5)) * (index % 2 == 0 ? 1 : -1) + index * 2.4f;
        float x = Mth.cos(turn) * width * (0.85f + 0.3f * (index % 3) / 2);
        float z = Mth.sin(turn) * width * (0.85f + 0.3f * (index % 3) / 2);
        float y = height * Mth.sin(index * 1.3f + time * 0.09f);
        float yaw = (float) Math.toDegrees(turn) + (index % 2 == 0 ? 0 : 180);
        if (body != null) {
            BeeMesh.body(body, poseStack, x, y, z, yaw, 0.75f);
        } else {
            BeeMesh.wings(wings, poseStack, x, y, z, yaw, 0.75f, time + index);
        }
    }

    BeeBallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BeeBallEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        LivingEntity host = entity.host();
        float width = 0.45f;
        float height = 0.4f;
        if (host != null) {
            Vec3 shift = host.getPosition(partialTick).subtract(entity.getPosition(partialTick)).add(0, host.getBbHeight() * 0.5, 0);
            poseStack.translate(shift.x, shift.y, shift.z);
            width = host.getBbWidth() * 0.5f + 0.35f;
            height = host.getBbHeight() * 0.5f;
        }
        VertexConsumer body = buffers.getBuffer(BeeMesh.BODY);
        for (int i = 0; i < BEES; i++) {
            draw(body, null, poseStack, i, time, width, height);
        }
        VertexConsumer wings = buffers.getBuffer(BeeMesh.WINGS);
        for (int i = 0; i < BEES; i++) {
            draw(null, wings, poseStack, i, time, width, height);
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BeeBallEntity entity) {
        return TEXTURE;
    }
}
