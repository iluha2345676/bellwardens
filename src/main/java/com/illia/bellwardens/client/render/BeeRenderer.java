package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.BeeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Одна бджола. Якщо несе мед, під нею світиться бурштинова крапля. */
final class BeeRenderer extends EntityRenderer<BeeEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/bee.png");
    private static final ResourceLocation HONEY = Bellwardens.id("textures/entity/honey.png");
    private static final float[] DROP = {0, 0.08f, 0.1f, 0.07f, 0.02f};

    BeeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BeeEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, 0.15f, 0);
        float facing = entity.getViewYRot(partialTick);
        BeeMesh.body(buffers.getBuffer(BeeMesh.BODY), poseStack, 0, 0, 0, facing, 1.3f);
        BeeMesh.wings(buffers.getBuffer(BeeMesh.WINGS), poseStack, 0, 0, 0, facing, 1.3f, time);
        if (entity.isLaden()) {
            poseStack.translate(0, -0.24f, 0);
            Meshes.lathe(buffers.getBuffer(RenderType.entityCutoutNoCull(HONEY)), poseStack.last(), DROP, 0.22f, LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BeeEntity entity) {
        return TEXTURE;
    }
}
