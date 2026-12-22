package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.LensEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Опукла лінза в мідному обідку й конус світла, що сходиться в цятку на землі. */
final class LensRenderer extends EntityRenderer<LensEntity> {
    private static final int SEGMENTS = 20;
    private static final float RADIUS = 1.1f;
    private static final float SPOT = 0.28f;
    private static final int SUN = 0xFFD98A;

    LensRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LensEntity lens, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = lens.tickCount + partialTick;
        float strength = lens.strength(partialTick);
        Vec3 focus = lens.focus(partialTick);
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucentEmissive(Meshes.GLASS));
        float bob = 0.06f * Mth.sin(time * 0.1f);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS + time * 0.02f;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS + time * 0.02f;
            // Дві опуклі поверхні й обідок між ними.
            for (int side = -1; side <= 1; side += 2) {
                ring(glass, pose, a, b, 0, bob + side * 0.22f, 0.6f, bob + side * 0.17f, 0xF4FFFC, 0.75f);
                ring(glass, pose, a, b, 0.6f, bob + side * 0.17f, RADIUS, bob, 0xA9E6E0, 0.6f);
            }
            ring(glass, pose, a, b, RADIUS, bob - 0.09f, RADIUS + 0.08f, bob + 0.09f, 0x6FB49C, 1);
            ring(glass, pose, a, b, RADIUS, bob + 0.09f, RADIUS + 0.08f, bob - 0.09f, 0x86BEA8, 1);
        }
        VertexConsumer beam = buffers.getBuffer(Meshes.LIGHT);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float fx = (float) focus.x;
            float fy = (float) focus.y + 0.06f;
            float fz = (float) focus.z;
            Meshes.glow(beam, pose, Mth.cos(a) * RADIUS * 0.9f, bob, Mth.sin(a) * RADIUS * 0.9f, SUN, 0.07f * strength);
            Meshes.glow(beam, pose, Mth.cos(b) * RADIUS * 0.9f, bob, Mth.sin(b) * RADIUS * 0.9f, SUN, 0.07f * strength);
            Meshes.glow(beam, pose, fx + Mth.cos(b) * SPOT, fy, fz + Mth.sin(b) * SPOT, 0xFFF3D0, 0.65f * strength);
            Meshes.glow(beam, pose, fx + Mth.cos(a) * SPOT, fy, fz + Mth.sin(a) * SPOT, 0xFFF3D0, 0.65f * strength);
            // Розсіяне сяйво навколо цятки.
            Meshes.glow(beam, pose, fx, fy, fz, 0xFFF3D0, 0.9f * strength);
            Meshes.glow(beam, pose, fx, fy, fz, 0xFFF3D0, 0.9f * strength);
            Meshes.glow(beam, pose, fx + Mth.cos(b) * 1.3f, fy, fz + Mth.sin(b) * 1.3f, SUN, 0);
            Meshes.glow(beam, pose, fx + Mth.cos(a) * 1.3f, fy, fz + Mth.sin(a) * 1.3f, SUN, 0);
        }
        super.render(lens, yaw, partialTick, poseStack, buffers, light);
    }

    private static void ring(VertexConsumer buffer, PoseStack.Pose pose, float a, float b, float r1, float y1, float r2, float y2,
                             int color, float alpha) {
        WaterMesh.vertex(buffer, pose, Mth.cos(a) * r1, y1, Mth.sin(a) * r1, 0.2f, 0.2f, color, alpha);
        WaterMesh.vertex(buffer, pose, Mth.cos(b) * r1, y1, Mth.sin(b) * r1, 0.4f, 0.2f, color, alpha);
        WaterMesh.vertex(buffer, pose, Mth.cos(b) * r2, y2, Mth.sin(b) * r2, 0.4f, 0.6f, color, alpha);
        WaterMesh.vertex(buffer, pose, Mth.cos(a) * r2, y2, Mth.sin(a) * r2, 0.2f, 0.6f, color, alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(LensEntity entity) {
        return Meshes.GLASS;
    }
}
