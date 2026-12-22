package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.NookEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Глухий кут: ватяні ковдри на мотузці по колу. Між ними лишаються щілини, щоб бачити ворога. */
final class NookRenderer extends EntityRenderer<NookEntity> {
    private static final ResourceLocation QUILT = Bellwardens.id("textures/entity/quilt.png");
    private static final int PANELS = 10;
    private static final float TOP = 1.75f;
    private static final float HEIGHT = 1.65f;

    NookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NookEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        float open = Mth.clamp(Math.min(time / 8, (entity.life() - time) / 8), 0, 1);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot() + 180f / PANELS));
        for (int i = 0; i < PANELS; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(360f * i / PANELS));
            poseStack.translate(0, TOP, NookEntity.RADIUS);
            poseStack.mulPose(Axis.XP.rotationDegrees(4 * Mth.sin(time * 0.08f + i * 1.7f)));
            panel(poseStack.last(), buffers.getBuffer(RenderType.entityTranslucent(QUILT)), 0.95f, HEIGHT * open, i, light);
            // Мотузка між сусідніми ковдрами.
            Meshes.box(buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.WOOD)), poseStack.last(), -1.3f, -0.03f, -0.03f, 1.3f, 0.03f, 0.03f, 0xFFC8B48C, light);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    private static void panel(PoseStack.Pose pose, VertexConsumer buffer, float half, float height, int index, int light) {
        int color = index % 2 == 0 ? 0xD8FFFFFF : 0xD8E8DCC8;
        float back = 0.05f;
        Meshes.lit(buffer, pose, -half, 0, 0, 0, 0, 0, 0, 1, color, light);
        Meshes.lit(buffer, pose, -half, -height, back, 0, 1, 0, 0, 1, color, light);
        Meshes.lit(buffer, pose, half, -height, back, 1, 1, 0, 0, 1, color, light);
        Meshes.lit(buffer, pose, half, 0, 0, 1, 0, 0, 0, 1, color, light);
    }

    @Override
    public ResourceLocation getTextureLocation(NookEntity entity) {
        return QUILT;
    }
}
