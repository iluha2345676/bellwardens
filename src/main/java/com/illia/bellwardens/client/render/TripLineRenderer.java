package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.TripLineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Перечіпка: два кілочки й линва над землею, що дрижить, коли її зачепили. */
final class TripLineRenderer extends EntityRenderer<TripLineEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/rope.png");
    private static final double HEIGHT = 0.38;

    private static void stake(MultiBufferSource buffers, PoseStack poseStack, Vec3 at, int light) {
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        Meshes.box(buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.WOOD)), poseStack.last(),
                -0.06f, -0.1f, -0.06f, 0.06f, 0.5f, 0.06f, -1, light);
        RopeMesh.loop(buffers.getBuffer(RopeMesh.TYPE), poseStack.last(), 0.09f, (float) HEIGHT, 0.04f, light);
        poseStack.popPose();
    }

    TripLineRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TripLineEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        Vec3 span = entity.span();
        if (entity.plucked() != entity.shownPlucks) {
            entity.shownPlucks = entity.plucked();
            entity.pluckedAt = entity.tickCount;
        }
        float since = entity.tickCount - entity.pluckedAt + partialTick;
        double tremble = entity.plucked() == 0 ? 0 : 0.22 * Math.sin(since * 2.4) * Math.exp(-since * 0.16);
        // Линва виростає від вузляра до другого кілочка.
        double grown = Math.min(1, (entity.tickCount + partialTick) / 5);
        Vec3 end = span.scale(grown);
        stake(buffers, poseStack, Vec3.ZERO, light);
        stake(buffers, poseStack, end, light);
        VertexConsumer buffer = buffers.getBuffer(RopeMesh.TYPE);
        RopeMesh.draw(buffer, poseStack.last(), new Vec3(0, HEIGHT, 0), end.add(0, HEIGHT, 0), 0.04 + tremble, 0.04f, light);
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(TripLineEntity entity) {
        return TEXTURE;
    }
}
