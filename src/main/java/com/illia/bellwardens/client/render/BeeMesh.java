package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Бджола зі світла: смугасте тільце й двоє крил, що миготять. Спільна для поодиноких бджіл, рою та обширу. */
public final class BeeMesh {
    public static final RenderType BODY = RenderType.entityCutoutNoCull(Bellwardens.id("textures/entity/bee.png"));
    public static final RenderType WINGS = RenderType.lightning();
    private static final float[] SHAPE = {0, 0.075f, 0.115f, 0.13f, 0.115f, 0.1f, 0.05f};
    private static final float LENGTH = 0.36f;

    private BeeMesh() {}

    /** Ставить бджолу в точку носом туди, куди показує yaw. */
    private static void place(PoseStack poseStack, float x, float y, float z, float yaw, float size) {
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.scale(size, size, size);
    }

    public static void body(VertexConsumer buffer, PoseStack poseStack, float x, float y, float z, float yaw, float size) {
        poseStack.pushPose();
        place(poseStack, x, y, z, yaw, size);
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        poseStack.translate(0, -LENGTH / 2, 0);
        Meshes.lathe(buffer, poseStack.last(), SHAPE, LENGTH, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    public static void wings(VertexConsumer buffer, PoseStack poseStack, float x, float y, float z, float yaw, float size, float time) {
        poseStack.pushPose();
        place(poseStack, x, y, z, yaw, size);
        PoseStack.Pose pose = poseStack.last();
        float lift = 0.12f + 0.16f * Mth.sin(time * 5 + x * 7);
        for (int side = -1; side <= 1; side += 2) {
            Meshes.glow(buffer, pose, 0, 0.1f, 0.05f, 0xFFF2C8, 0.8f);
            Meshes.glow(buffer, pose, side * 0.3f, 0.1f + lift, 0.08f, 0xFFF2C8, 0.35f);
            Meshes.glow(buffer, pose, side * 0.26f, 0.1f + lift, -0.12f, 0xFFF2C8, 0.35f);
            Meshes.glow(buffer, pose, 0, 0.1f, -0.06f, 0xFFF2C8, 0.8f);
        }
        poseStack.popPose();
    }
}
