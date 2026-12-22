package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.ShallowsEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Малює мілину: коло води з брижами та світлою облямівкою. */
final class ShallowsRenderer extends EntityRenderer<ShallowsEntity> {
    private static final int SEGMENTS = 40;
    /** Кільця від центру до краю: частка радіуса, колір, прозорість. */
    private static final float[] RINGS = {0, 0.35f, 0.7f, 0.93f, 1};
    private static final int[] COLORS = {0x1E6E78, 0x2E8890, 0x4FB3AE, 0xD8F4E4, 0xF4FBEF};
    private static final float[] ALPHAS = {0.45f, 0.5f, 0.55f, 0.75f, 0};

    ShallowsRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ShallowsEntity shallows, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float age = shallows.tickCount + partialTick;
        float radius = shallows.radius(partialTick);
        VertexConsumer buffer = buffers.getBuffer(WaterMesh.RENDER_TYPE);
        PoseStack.Pose pose = poseStack.last();
        for (int ring = 0; ring < RINGS.length - 1; ring++) {
            for (int i = 0; i < SEGMENTS; i++) {
                point(buffer, pose, radius, ring, i, age);
                point(buffer, pose, radius, ring, i + 1, age);
                point(buffer, pose, radius, ring + 1, i + 1, age);
                point(buffer, pose, radius, ring + 1, i, age);
            }
        }
        super.render(shallows, yaw, partialTick, poseStack, buffers, light);
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, float radius, int ring, int segment, float age) {
        float angle = Mth.TWO_PI * (segment % SEGMENTS) / SEGMENTS;
        float distance = RINGS[ring] * radius * (1 + 0.03f * RINGS[ring] * Mth.sin(angle * 5 + age * 0.12f));
        float x = Mth.cos(angle) * distance;
        float z = Mth.sin(angle) * distance;
        float y = 0.07f + 0.03f * Mth.sin(distance * 2.4f - age * 0.25f);
        WaterMesh.vertex(buffer, pose, x, y, z, x * 0.25f + age * 0.004f, z * 0.25f + age * 0.003f, COLORS[ring], ALPHAS[ring]);
    }

    @Override
    public ResourceLocation getTextureLocation(ShallowsEntity entity) {
        return WaterMesh.TEXTURE;
    }
}
