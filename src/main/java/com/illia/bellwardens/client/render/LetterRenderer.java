package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Конверт із сургучем. Той самий вигляд мають і звичайні листи, і великі листи «Останньої адреси». */
final class LetterRenderer<T extends AbilityEntity> extends EntityRenderer<T> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/envelope.png");
    private final float size;

    LetterRenderer(EntityRendererProvider.Context context, float size) {
        super(context);
        this.size = size;
    }

    @Override
    public void render(T letter, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = letter.tickCount + partialTick;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        poseStack.pushPose();
        poseStack.translate(0, 0.2f * size, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-letter.getViewYRot(partialTick)));
        poseStack.mulPose(Axis.XP.rotationDegrees(letter.getViewXRot(partialTick) + 62 + 8 * Mth.sin(time * 0.7f)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(14 * Mth.sin(time * 0.45f)));
        PoseStack.Pose pose = poseStack.last();
        float half = 0.36f * size;
        float tall = 0.25f * size;
        float thick = 0.018f * size;
        // Лице з адресою, спинка з клапаном і сургучем.
        face(buffer, pose, half, tall, thick, 0, light, 1);
        face(buffer, pose, half, tall, -thick, 0.5f, light, -1);
        poseStack.popPose();
        super.render(letter, yaw, partialTick, poseStack, buffers, light);
    }

    private static void face(VertexConsumer buffer, PoseStack.Pose pose, float half, float tall, float z, float v, int light, int side) {
        int bright = LightTexture.pack(Math.max(9, LightTexture.block(light)), LightTexture.sky(light));
        Meshes.lit(buffer, pose, -half * side, -tall, z, 0, v + 0.5f, 0, 1, 0, -1, bright);
        Meshes.lit(buffer, pose, half * side, -tall, z, 1, v + 0.5f, 0, 1, 0, -1, bright);
        Meshes.lit(buffer, pose, half * side, tall, z, 1, v, 0, 1, 0, -1, bright);
        Meshes.lit(buffer, pose, -half * side, tall, z, 0, v, 0, 1, 0, -1, bright);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
