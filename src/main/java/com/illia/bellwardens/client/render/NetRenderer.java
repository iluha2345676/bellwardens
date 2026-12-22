package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.NetEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Невід: сітка з ромбів. У польоті кружляє, на землі горбиться над тими, кого накрила. */
final class NetRenderer extends EntityRenderer<NetEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/rope.png");
    private static final int RINGS = 4;
    private static final int SPOKES = 12;

    /** Вузлик сітки: номер кола від середини й місце на колі. */
    private static Vec3 knot(int ring, float spoke, float radius, boolean spread, float time) {
        float shift = ring % 2 == 0 || ring == RINGS ? 0 : 0.5f;
        float angle = Mth.TWO_PI * (spoke == (int) spoke ? spoke + (ring % 2 == 1 ? shift : 0) : spoke) / SPOKES;
        float out = (float) ring / RINGS;
        float height = spread ? 1.5f * (1 - out * out) + 0.05f + 0.05f * Mth.sin(time * 0.35f + angle * 3) * (1 - out)
                : 0.35f * Mth.sin(out * 3 + time * 0.5f);
        return new Vec3(Mth.cos(angle) * radius * out, height, Mth.sin(angle) * radius * out);
    }

    NetRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NetEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        VertexConsumer buffer = buffers.getBuffer(RopeMesh.TYPE);
        float time = entity.tickCount + partialTick;
        boolean spread = entity.isSpread();
        float radius = spread ? entity.radius() : entity.radius() * Mth.clamp(0.25f + time * 0.05f, 0.25f, 0.8f);
        poseStack.pushPose();
        if (!spread) {
            poseStack.mulPose(Axis.YP.rotationDegrees(time * 24));
            poseStack.mulPose(Axis.XP.rotationDegrees(18));
        }
        PoseStack.Pose pose = poseStack.last();
        for (int ring = 1; ring <= RINGS; ring++) {
            for (int i = 0; i < SPOKES; i++) {
                Vec3 inner = knot(ring - 1, i, radius, spread, time);
                Vec3 innerNext = knot(ring - 1, i + 1, radius, spread, time);
                Vec3 outer = knot(ring, i + (ring % 2 == 0 ? 0 : 0.5f), radius, spread, time);
                // Навскісні нитки складаються в ромби.
                RopeMesh.draw(buffer, pose, inner, outer, 0, 0.028f, light);
                RopeMesh.draw(buffer, pose, innerNext, outer, 0, 0.028f, light);
                if (ring == RINGS) {
                    RopeMesh.draw(buffer, pose, outer, knot(ring, i + 1 + (ring % 2 == 0 ? 0 : 0.5f), radius, spread, time), 0, 0.05f, light);
                }
            }
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(NetEntity entity) {
        return TEXTURE;
    }
}
