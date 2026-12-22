package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.ClayLumpEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Грудка глини: м'яка нерівна куля, що перекидається в польоті. */
final class ClayLumpRenderer extends EntityRenderer<ClayLumpEntity> {
    private static final float[] SHAPE = {0, 0.19f, 0.27f, 0.25f, 0.29f, 0.17f, 0};

    ClayLumpRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ClayLumpEntity lump, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = lump.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, 0.25f, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-lump.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(time * 22));
        poseStack.translate(0, -0.25f, 0);
        Meshes.lathe(buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.CLAY)), poseStack.last(), SHAPE, 0.5f, light);
        poseStack.popPose();
        super.render(lump, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ClayLumpEntity entity) {
        return Meshes.CLAY;
    }
}
