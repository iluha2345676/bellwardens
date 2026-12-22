package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.HungLanternEntity;
import com.illia.bellwardens.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Встромлений ліхтар: сама зброя стоїть у землі, а на траві лежить тепле коло. */
final class HungLanternRenderer extends EntityRenderer<HungLanternEntity> {
    private static final int SEGMENTS = 40;

    HungLanternRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HungLanternEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        float open = Mth.clamp(Math.min(time / 8, (HungLanternEntity.LIFE - time) / 20), 0, 1);
        poseStack.pushPose();
        poseStack.translate(0, 1.0, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(4));
        poseStack.scale(1.35f, 1.35f, 1.35f);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(ModItems.GUIDE_LANTERN.get()), ItemDisplayContext.NONE,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, buffers, entity.level(), 0);
        poseStack.popPose();
        float radius = HungLanternEntity.RADIUS * open;
        VertexConsumer glow = buffers.getBuffer(Meshes.LIGHT);
        PoseStack.Pose pose = poseStack.last();
        float flicker = 0.9f + 0.1f * Mth.sin(time * 0.4f) * Mth.sin(time * 0.17f);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = -Mth.TWO_PI * i / SEGMENTS;
            float b = -Mth.TWO_PI * (i + 1) / SEGMENTS;
            Meshes.glow(glow, pose, 0, 0.04f, 0, 0xFFC25A, 0.34f * flicker);
            Meshes.glow(glow, pose, 0, 0.04f, 0, 0xFFC25A, 0.34f * flicker);
            Meshes.glow(glow, pose, Mth.cos(a) * radius, 0.04f, Mth.sin(a) * radius, 0xF0A030, 0.06f);
            Meshes.glow(glow, pose, Mth.cos(b) * radius, 0.04f, Mth.sin(b) * radius, 0xF0A030, 0.06f);
            edge(glow, pose, a, b, radius, flicker);
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    private static void edge(VertexConsumer glow, PoseStack.Pose pose, float a, float b, float radius, float flicker) {
        float inner = radius - 0.12f;
        Meshes.glow(glow, pose, Mth.cos(a) * inner, 0.05f, Mth.sin(a) * inner, 0xFFD27A, 0.5f * flicker);
        Meshes.glow(glow, pose, Mth.cos(a) * radius, 0.05f, Mth.sin(a) * radius, 0xFFD27A, 0.5f * flicker);
        Meshes.glow(glow, pose, Mth.cos(b) * radius, 0.05f, Mth.sin(b) * radius, 0xFFD27A, 0.5f * flicker);
        Meshes.glow(glow, pose, Mth.cos(b) * inner, 0.05f, Mth.sin(b) * inner, 0xFFD27A, 0.5f * flicker);
    }

    @Override
    public ResourceLocation getTextureLocation(HungLanternEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
