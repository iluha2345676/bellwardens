package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.StampEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Марка над головою адресата. Відправник бачить її крізь стіни, решта лише зблизька. */
final class StampRenderer extends EntityRenderer<StampEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/stamp.png");

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, float half, int color) {
        buffer.addVertex(pose, -half, -half, 0).setColor(color).setUv(0, 1).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(pose, half, -half, 0).setColor(color).setUv(1, 1).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(pose, half, half, 0).setColor(color).setUv(1, 0).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(pose, -half, half, 0).setColor(color).setUv(0, 0).setLight(LightTexture.FULL_BRIGHT);
    }

    StampRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(StampEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        LivingEntity target = entity.target();
        if (target != null) {
            float time = entity.tickCount + partialTick;
            boolean own = Minecraft.getInstance().player != null && entity.senderId() == Minecraft.getInstance().player.getId();
            Vec3 above = target.getPosition(partialTick).subtract(entity.getPosition(partialTick)).add(0, target.getBbHeight() + 0.75, 0);
            // Перші тіки марка падає зверху, мов її щойно приклеїли.
            float drop = Mth.clamp(1 - time / 6, 0, 1);
            float size = 0.3f + drop * 0.5f;
            if (own) {
                // Здалеку марка не меншає, тому адресата видно через усю залу.
                size *= Math.max(1, (float) Math.sqrt(entityRenderDispatcher.distanceToSqr(target)) / 14);
            }
            poseStack.pushPose();
            poseStack.translate(above.x, above.y + drop * 0.8f + 0.05f * Mth.sin(time * 0.12f), above.z);
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            poseStack.mulPose(Axis.ZP.rotationDegrees(8 * Mth.sin(time * 0.09f)));
            PoseStack.Pose pose = poseStack.last();
            if (own) {
                quad(buffers.getBuffer(RenderType.textSeeThrough(TEXTURE)), pose, size, 0x90FFFFFF);
            }
            quad(buffers.getBuffer(RenderType.text(TEXTURE)), pose, size, -1);
            poseStack.popPose();
        }
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(StampEntity entity) {
        return TEXTURE;
    }
}
