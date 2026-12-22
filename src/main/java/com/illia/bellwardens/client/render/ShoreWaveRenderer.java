package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.ShoreWaveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Малює вал: зігнуте полотно води з пінним гребенем, нижче з боків. */
final class ShoreWaveRenderer extends EntityRenderer<ShoreWaveEntity> {
    /** Профіль хвилі від підніжжя ззаду до завитка спереду: зсув уперед і висота. */
    private static final float[][] PROFILE = {
            {-1.5f, 0}, {-0.9f, 0.45f}, {-0.45f, 1.05f}, {-0.05f, 1.65f}, {0.4f, 2.0f}, {0.8f, 1.9f}, {0.95f, 1.55f}};
    private static final int COLUMNS = 16;
    private static final int DEEP = 0x1E6E78;
    private static final int LIGHT = 0x7FD6C4;
    private static final int CREST = 0xF4FBEF;

    ShoreWaveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ShoreWaveEntity wave, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float age = wave.tickCount + partialTick;
        float rise = Mth.clamp(age / 5, 0, 1);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-wave.getYRot()));
        VertexConsumer buffer = buffers.getBuffer(WaterMesh.RENDER_TYPE);
        PoseStack.Pose pose = poseStack.last();
        for (int column = 0; column < COLUMNS; column++) {
            for (int row = 0; row < PROFILE.length - 1; row++) {
                point(buffer, pose, wave.width(), column, row, age, rise);
                point(buffer, pose, wave.width(), column + 1, row, age, rise);
                point(buffer, pose, wave.width(), column + 1, row + 1, age, rise);
                point(buffer, pose, wave.width(), column, row + 1, age, rise);
            }
        }
        poseStack.popPose();
        super.render(wave, yaw, partialTick, poseStack, buffers, light);
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, float width, int column, int row, float age, float rise) {
        float side = (float) column / COLUMNS * 2 - 1;
        float up = (float) row / (PROFILE.length - 1);
        float height = rise * (1 - 0.55f * side * side) * (0.92f + 0.08f * Mth.sin(age * 0.6f + side * 7));
        // Краї відстають, тому вал вигнутий підковою.
        float z = PROFILE[row][0] - side * side * 0.8f;
        int color = up > 0.62f ? WaterMesh.mix(LIGHT, CREST, (up - 0.62f) / 0.38f) : WaterMesh.mix(DEEP, LIGHT, up / 0.62f);
        WaterMesh.vertex(buffer, pose, side * width / 2, PROFILE[row][1] * height, z,
                side * width / 6, up * 0.9f - age * 0.04f, color, 0.5f + 0.4f * up);
    }

    @Override
    public ResourceLocation getTextureLocation(ShoreWaveEntity entity) {
        return WaterMesh.TEXTURE;
    }
}
