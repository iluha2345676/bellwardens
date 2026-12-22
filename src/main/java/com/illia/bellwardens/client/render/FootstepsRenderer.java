package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.FootstepsEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Чужі кроки: відбитки чобіт, що з'являються один за одним і повільно зникають. */
final class FootstepsRenderer extends EntityRenderer<FootstepsEntity> {
    private static final ResourceLocation PRINT = Bellwardens.id("textures/entity/footprint.png");

    FootstepsRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FootstepsEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        Vec3 origin = entity.getPosition(partialTick);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(PRINT));
        for (FootstepsEntity.Print print : entity.prints()) {
            float age = time - print.bornAt();
            float alpha = Mth.clamp(age / 2, 0, 1) * Mth.clamp((FootstepsEntity.PRINT_LIFE - age) / 25, 0, 1);
            poseStack.pushPose();
            poseStack.translate(print.place().x - origin.x, print.place().y - origin.y + 0.02, print.place().z - origin.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(-print.yaw()));
            poseStack.translate(print.left() ? 0.17f : -0.17f, 0, 0);
            float half = 0.21f;
            int color = 0xFFFFFF | (int) (alpha * 230) << 24;
            float u = print.left() ? 0 : 1;
            PoseStack.Pose pose = poseStack.last();
            Meshes.lit(buffer, pose, -half, 0, -half, u, 1, 0, 1, 0, color, light);
            Meshes.lit(buffer, pose, -half, 0, half, u, 0, 0, 1, 0, color, light);
            Meshes.lit(buffer, pose, half, 0, half, 1 - u, 0, 0, 1, 0, color, light);
            Meshes.lit(buffer, pose, half, 0, -half, 1 - u, 1, 0, 1, 0, color, light);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FootstepsEntity entity) {
        return PRINT;
    }
}
