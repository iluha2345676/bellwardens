package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.AnchorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Модель якоря GeckoLib і ланцюг із мідних ланок, що трохи провисає. */
final class AnchorRenderer extends GeoEntityRenderer<AnchorEntity> {
    private static final ResourceLocation CHAIN = Bellwardens.id("textures/entity/chain.png");
    private static final float LINK = 0.4f;
    private static final float LINK_WIDTH = 0.17f;
    private static final int MAX_LINKS = 80;
    private static final float SCALE = 1.5f;
    /** Мідь ледь світиться відгоном, тому якір видно й у темряві. */
    private static final int GLOW = 11;

    AnchorRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("anchor")));
        withScale(SCALE);
    }

    @Override
    public void render(AnchorEntity anchor, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        int light = LightTexture.pack(Math.max(GLOW, LightTexture.block(packedLight)), LightTexture.sky(packedLight));
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-anchor.getYRot()));
        super.render(anchor, yaw, partialTick, poseStack, buffers, light);
        poseStack.popPose();
        Entity end = anchor.chained();
        if (end != null) {
            Vec3 from = new Vec3(0, (anchor.isStuck() ? 0.9 : 0.3) * SCALE, 0);
            Vec3 to = end.getPosition(partialTick).add(0, end.getBbHeight() * 0.5, 0)
                    .subtract(anchor.getPosition(partialTick));
            renderChain(from, to, poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(CHAIN)), light);
        }
    }

    private static void renderChain(Vec3 from, Vec3 to, PoseStack poseStack, VertexConsumer buffer, int light) {
        Vec3 line = to.subtract(from);
        int links = Mth.clamp((int) Math.ceil(line.length() / LINK), 1, MAX_LINKS);
        float yaw = (float) Mth.atan2(line.x, line.z);
        float pitch = (float) -Mth.atan2(line.y, line.horizontalDistance());
        for (int i = 0; i < links; i++) {
            float t = (i + 0.5f) / links;
            Vec3 middle = from.add(line.scale(t));
            poseStack.pushPose();
            poseStack.translate(middle.x, middle.y - Mth.sin(t * Mth.PI) * 0.25f, middle.z);
            poseStack.mulPose(Axis.YP.rotation(yaw));
            poseStack.mulPose(Axis.XP.rotation(pitch));
            // Кожна друга ланка повернута на чверть оберту.
            poseStack.mulPose(Axis.ZP.rotationDegrees(i % 2 == 0 ? 45 : 135));
            PoseStack.Pose pose = poseStack.last();
            float half = (float) (line.length() / links) * 0.62f;
            corner(buffer, pose, -LINK_WIDTH, -half, 0, 0, light);
            corner(buffer, pose, LINK_WIDTH, -half, 1, 0, light);
            corner(buffer, pose, LINK_WIDTH, half, 1, 1, light);
            corner(buffer, pose, -LINK_WIDTH, half, 0, 1, light);
            poseStack.popPose();
        }
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float z, float u, float v, int light) {
        buffer.addVertex(pose, x, 0, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, 0, 1, 0);
    }
}
