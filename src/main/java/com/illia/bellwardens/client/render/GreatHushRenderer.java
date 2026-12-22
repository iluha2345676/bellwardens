package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.GreatHushEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Велика тиша: по землі розходяться кола звуку й застигають розірваними, а край ледь світиться. */
final class GreatHushRenderer extends EntityRenderer<GreatHushEntity> {
    private static final ResourceLocation FLOOR = Bellwardens.id("textures/entity/hush_floor.png");
    private static final int SEGMENTS = 48;

    GreatHushRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GreatHushEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        float open = Mth.clamp(time / 10, 0, 1);
        float left = Mth.clamp(1 - time / entity.life(), 0, 1);
        float radius = entity.radius();
        PoseStack.Pose pose = poseStack.last();
        Meshes.disc(buffers.getBuffer(RenderType.entityTranslucent(FLOOR)), pose, radius * open, 0.03f, time * 0.002f, 0xFFFFFF, 0.85f, LightTexture.FULL_BRIGHT);
        VertexConsumer glow = buffers.getBuffer(Meshes.LIGHT);
        // Завіса нижчає, поки минає час: коли вона зникне, усе проковтнуте зазвучить.
        float height = 0.3f + 2.2f * left * open;
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float r = radius * open;
            for (int face = 0; face < 2; face++) {
                float from = face == 0 ? a : b;
                float to = face == 0 ? b : a;
                Meshes.glow(glow, pose, Mth.cos(from) * r, 0.03f, Mth.sin(from) * r, 0xEDE6D6, 0.34f);
                Meshes.glow(glow, pose, Mth.cos(to) * r, 0.03f, Mth.sin(to) * r, 0xEDE6D6, 0.34f);
                Meshes.glow(glow, pose, Mth.cos(to) * r, height, Mth.sin(to) * r, 0xEDE6D6, 0);
                Meshes.glow(glow, pose, Mth.cos(from) * r, height, Mth.sin(from) * r, 0xEDE6D6, 0);
            }
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(GreatHushEntity entity) {
        return FLOOR;
    }
}
