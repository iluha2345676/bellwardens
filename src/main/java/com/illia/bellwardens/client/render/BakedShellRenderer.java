package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.construct.BakedShellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Череп'яна шкаралупа: глек навколо ворога, з вінець якого визирає голова. */
final class BakedShellRenderer extends EntityRenderer<BakedShellEntity> {
    private static final float[] SHAPE = {0.62f, 0.82f, 0.96f, 1, 0.95f, 0.82f, 0.68f, 0.62f, 0.74f};

    BakedShellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BakedShellEntity shell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        LivingEntity target = shell.target();
        if (target != null) {
            float rise = Mth.clamp((shell.tickCount + partialTick) / 5, 0, 1);
            float radius = target.getBbWidth() * 0.85f;
            float[] radii = new float[SHAPE.length];
            for (int i = 0; i < radii.length; i++) {
                radii[i] = SHAPE[i] * radius;
            }
            Meshes.lathe(buffers.getBuffer(RenderType.entityCutoutNoCull(Meshes.FIRED_CLAY)), poseStack.last(), radii,
                    target.getBbHeight() * 0.82f * rise, light);
        }
        super.render(shell, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BakedShellEntity entity) {
        return Meshes.FIRED_CLAY;
    }
}
