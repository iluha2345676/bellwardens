package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.PlotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Крейдяна ділянка: кілочки з позначками, біла лінія між ними, а після замикання невисока завіса пилу. */
final class PlotRenderer extends EntityRenderer<PlotEntity> {
    private static final ResourceLocation CHALK = ResourceLocation.withDefaultNamespace("textures/block/calcite.png");

    PlotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PlotEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        int marks = entity.marks();
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < marks; i++) {
            Vec3 at = entity.corner(i);
            VertexConsumer chalk = buffers.getBuffer(RenderType.entityCutoutNoCull(CHALK));
            float x = (float) at.x;
            float y = (float) at.y;
            float z = (float) at.z;
            Meshes.box(chalk, pose, x - 0.06f, y, z - 0.06f, x + 0.06f, y + 0.55f, z + 0.06f, 0xFFF4F0E4, light);
            Meshes.box(chalk, pose, x - 0.3f, y + 0.01f, z - 0.05f, x + 0.3f, y + 0.03f, z + 0.05f, -1, light);
            Meshes.box(chalk, pose, x - 0.05f, y + 0.01f, z - 0.3f, x + 0.05f, y + 0.03f, z + 0.3f, -1, light);
        }
        VertexConsumer glow = buffers.getBuffer(Meshes.LIGHT);
        int sides = entity.isClosed() ? 3 : marks - 1;
        for (int i = 0; i < sides; i++) {
            Vec3 a = entity.corner(i);
            Vec3 b = entity.corner((i + 1) % 3);
            wall(glow, pose, a, b, entity.isClosed() ? 0.9f + 0.15f * Mth.sin(time * 0.15f + i) : 0.12f, entity.isClosed() ? 0.5f : 0.35f);
            wall(glow, pose, b, a, entity.isClosed() ? 0.9f + 0.15f * Mth.sin(time * 0.15f + i) : 0.12f, entity.isClosed() ? 0.5f : 0.35f);
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    private static void wall(VertexConsumer glow, PoseStack.Pose pose, Vec3 a, Vec3 b, float height, float alpha) {
        Meshes.glow(glow, pose, (float) a.x, (float) a.y + 0.03f, (float) a.z, 0xF4F0E4, alpha);
        Meshes.glow(glow, pose, (float) b.x, (float) b.y + 0.03f, (float) b.z, 0xF4F0E4, alpha);
        Meshes.glow(glow, pose, (float) b.x, (float) b.y + height, (float) b.z, 0xF4F0E4, 0);
        Meshes.glow(glow, pose, (float) a.x, (float) a.y + height, (float) a.z, 0xF4F0E4, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(PlotEntity entity) {
        return CHALK;
    }
}
