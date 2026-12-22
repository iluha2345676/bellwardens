package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.expanse.ClientExpanse;
import com.illia.bellwardens.entity.expanse.WindowEntity;
import com.illia.bellwardens.technique.glass.WindowRhythm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Вікно обширу: мідна рама з шістьма шибками. Скло теплішає, коли промінь набирає сили. */
final class WindowRenderer extends EntityRenderer<WindowEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/window.png");
    private static final ResourceLocation BROKEN = Bellwardens.id("textures/entity/window_broken.png");
    private static final float HALF = 1.15f;
    private static final float HEIGHT = 4.6f;
    private static final float DEPTH = 0.14f;

    WindowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(WindowEntity window, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float charge = window.isBroken() ? 0 : WindowRhythm.charge(ClientExpanse.age(partialTick));
        int color = WaterMesh.mix(0xD8E6EA, 0xFFF0C0, charge);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(window.isBroken() ? BROKEN : TEXTURE));
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-window.getYRot()));
        PoseStack.Pose pose = poseStack.last();
        for (int side = -1; side <= 1; side += 2) {
            quad(buffer, pose, -HALF, 0, side * DEPTH, HALF, HEIGHT, side * DEPTH, 0, 1, color);
        }
        // Торці рами: вузька смуга міді з краю текстури.
        quad(buffer, pose, -HALF, 0, -DEPTH, -HALF, HEIGHT, DEPTH, 0, 0.06f, 0x9CB8A8);
        quad(buffer, pose, HALF, 0, -DEPTH, HALF, HEIGHT, DEPTH, 0, 0.06f, 0x9CB8A8);
        poseStack.popPose();
        super.render(window, yaw, partialTick, poseStack, buffers, light);
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2,
                             float u1, float u2, int color) {
        WaterMesh.vertex(buffer, pose, x1, y1, z1, u1, 1, color, 1);
        WaterMesh.vertex(buffer, pose, x2, y1, z2, u2, 1, color, 1);
        WaterMesh.vertex(buffer, pose, x2, y2, z2, u2, 0, color, 1);
        WaterMesh.vertex(buffer, pose, x1, y2, z1, u1, 0, color, 1);
    }

    @Override
    public ResourceLocation getTextureLocation(WindowEntity entity) {
        return TEXTURE;
    }
}
