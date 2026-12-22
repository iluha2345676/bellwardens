package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.GearEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Шестерня: шари вирізаного зубчастого кола й латунний обід, що повторює кожен зубець. Обертається рівно настільки, наскільки прокотилася. */
final class GearRenderer extends EntityRenderer<GearEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/gear.png");
    private static final ResourceLocation BRASS = Bellwardens.id("textures/entity/brass.png");
    private static final int TEETH = 12;
    /** Радіуси вершин і западин та ширина зубця такі самі, як на текстурі. */
    private static final float TIP = 31 / 32f;
    private static final float ROOT = 26 / 32f;
    private static final float BORE = 18 / 32f;
    private static final float TOOTH = 0.55f;
    private static final int LAYERS = 7;
    private static final float THICKNESS = 0.26f;
    private static final float TURN = 0.5f / GearEntity.RADIUS;
    private static final float HALF = GearEntity.RADIUS * 1.08f;

    private static void face(VertexConsumer buffer, PoseStack.Pose pose, float x, int color, int light) {
        int side = x < 0 ? -1 : 1;
        Meshes.lit(buffer, pose, x, -HALF, -HALF, 0, 1, side, 0, 0, color, light);
        Meshes.lit(buffer, pose, x, -HALF, HALF, 1, 1, side, 0, 0, color, light);
        Meshes.lit(buffer, pose, x, HALF, HALF, 1, 0, side, 0, 0, color, light);
        Meshes.lit(buffer, pose, x, HALF, -HALF, 0, 0, side, 0, 0, color, light);
    }

    /** Смужка впоперек обода між двома точками зубчастого краю. */
    private static void band(VertexConsumer buffer, PoseStack.Pose pose, float turnA, float radiusA, float turnB, float radiusB, int side, int light) {
        float angleA = turnA * Mth.TWO_PI / TEETH;
        float angleB = turnB * Mth.TWO_PI / TEETH;
        float zA = Mth.cos(angleA) * radiusA * HALF;
        float yA = -Mth.sin(angleA) * radiusA * HALF;
        float zB = Mth.cos(angleB) * radiusB * HALF;
        float yB = -Mth.sin(angleB) * radiusB * HALF;
        float length = Mth.sqrt((zB - zA) * (zB - zA) + (yB - yA) * (yB - yA));
        float ny = side * (zB - zA) / length;
        float nz = side * (yA - yB) / length;
        float half = THICKNESS / 2;
        Meshes.lit(buffer, pose, -half, yA, zA, 0, 0, 0, ny, nz, -1, light);
        Meshes.lit(buffer, pose, half, yA, zA, 0.5f, 0, 0, ny, nz, -1, light);
        Meshes.lit(buffer, pose, half, yB, zB, 0.5f, length, 0, ny, nz, -1, light);
        Meshes.lit(buffer, pose, -half, yB, zB, 0, length, 0, ny, nz, -1, light);
    }

    private static void rim(VertexConsumer buffer, PoseStack.Pose pose, int light) {
        for (int tooth = 0; tooth < TEETH; tooth++) {
            band(buffer, pose, tooth, ROOT, tooth, TIP, 1, light);
            band(buffer, pose, tooth, TIP, tooth + TOOTH, TIP, 1, light);
            band(buffer, pose, tooth + TOOTH, TIP, tooth + TOOTH, ROOT, 1, light);
            band(buffer, pose, tooth + TOOTH, ROOT, tooth + 1, ROOT, 1, light);
            band(buffer, pose, tooth, BORE, tooth + 1, BORE, -1, light);
        }
    }

    GearRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GearEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, GearEntity.RADIUS, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getViewYRot(partialTick)));
        poseStack.mulPose(Axis.XP.rotation(time * TURN));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (int layer = 0; layer < LAYERS; layer++) {
            face(buffer, poseStack.last(), THICKNESS * ((float) layer / (LAYERS - 1) - 0.5f), layer == 0 || layer == LAYERS - 1 ? -1 : 0xFFB08A50, light);
        }
        rim(buffers.getBuffer(RenderType.entityCutoutNoCull(BRASS)), poseStack.last(), light);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(GearEntity entity) {
        return TEXTURE;
    }
}
