package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.FrostPatchEntity;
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

/** Листок морозного візерунка: плаский малюнок на землі, а після Криголама гроно льодяних шпилів. */
final class FrostPatchRenderer extends EntityRenderer<FrostPatchEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/frost_fern.png");
    private static final float GROW_TICKS = 7;
    private static final float FADE_TICKS = 40;
    private static final int SPIKES = 7;

    /** Шпилі вистрілюють за два тіки, а наприкінці осідають. */
    private static void spikes(FrostPatchEntity entity, PoseStack.Pose pose, VertexConsumer buffer, float partialTick) {
        float left = entity.ticksLeft() - partialTick;
        float rise = Math.min(1, (FrostPatchEntity.SPIKE_TICKS - left) / 2.5f) * Mth.clamp(left / 5, 0, 1);
        for (int i = 0; i < SPIKES; i++) {
            float turn = i * 2.4f + entity.getId();
            float reach = i == 0 ? 0 : 0.45f + 0.12f * (i % 4);
            float tall = (i == 0 ? 2.1f : 0.8f + 0.22f * ((i * 3 + entity.getId()) % 4)) * rise;
            Meshes.spike(buffer, pose, Mth.cos(turn) * reach, 0, Mth.sin(turn) * reach, 0.24f, tall,
                    Mth.cos(turn) * reach * 0.6f, Mth.sin(turn) * reach * 0.6f, -1, LightTexture.FULL_BRIGHT);
        }
    }

    FrostPatchRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FrostPatchEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        if (entity.isShattered()) {
            spikes(entity, poseStack.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.ICE)), partialTick);
        } else {
            float grown = Mth.clamp(time / GROW_TICKS, 0.05f, 1);
            float fade = Mth.clamp((entity.ticksLeft() - partialTick) / FADE_TICKS, 0, 1);
            float half = FrostPatchEntity.RADIUS * 1.15f * grown * (2 - grown);
            // Кожен листок лежить на волосину вище за сусіда, щоб вони не миготіли.
            float y = 0.02f + entity.getId() % 8 * 0.003f;
            int color = 0xFFFFFF | (int) (fade * 235) << 24;
            PoseStack.Pose pose = poseStack.last();
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
            int bright = LightTexture.pack(Math.max(8, LightTexture.block(light)), LightTexture.sky(light));
            Meshes.lit(buffer, pose, -half, y, -half, 0, 1, 0, 1, 0, color, bright);
            Meshes.lit(buffer, pose, -half, y, half, 0, 0, 0, 1, 0, color, bright);
            Meshes.lit(buffer, pose, half, y, half, 1, 0, 0, 1, 0, color, bright);
            Meshes.lit(buffer, pose, half, y, -half, 1, 1, 0, 1, 0, color, bright);
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FrostPatchEntity entity) {
        return TEXTURE;
    }
}
