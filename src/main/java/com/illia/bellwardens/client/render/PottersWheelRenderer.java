package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.PottersWheelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Гончарний круг: диск мокрої глини обертається над землею, а посередині росте глиняний горбок. */
final class PottersWheelRenderer extends EntityRenderer<PottersWheelEntity> {
    private static final float[] MOUND = {0.9f, 0.62f, 0.5f, 0.42f, 0.46f, 0.3f, 0};

    PottersWheelRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PottersWheelEntity wheel, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float radius = wheel.radius(partialTick);
        float angle = wheel.angle(partialTick);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.WHEEL));
        Meshes.disc(buffer, poseStack.last(), radius, 0.14f, angle, 0xFFFFFF, 1, light);
        Meshes.disc(buffer, poseStack.last(), radius * 1.02f, 0.05f, angle, 0x8A6A52, 1, light);
        float grown = Math.min(1, (wheel.tickCount + partialTick) / 60) * radius / 4;
        Meshes.lathe(buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.CLAY)), poseStack.last(), scaled(grown), 0.12f + 0.9f * grown, light);
        super.render(wheel, yaw, partialTick, poseStack, buffers, light);
    }

    private static float[] scaled(float factor) {
        float[] result = MOUND.clone();
        for (int i = 0; i < result.length; i++) {
            result[i] *= factor;
        }
        return result;
    }

    @Override
    public ResourceLocation getTextureLocation(PottersWheelEntity entity) {
        return Meshes.WHEEL;
    }
}
