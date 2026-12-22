package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.construct.KilnEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Гончарна піч. Жар в усті світиться сам: його малює окремий шар із текстури kiln_glowmask. */
final class KilnRenderer extends GeoEntityRenderer<KilnEntity> {
    KilnRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("kiln")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        withScale(1.4f);
    }

    @Override
    public void render(KilnEntity kiln, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-kiln.getYRot()));
        super.render(kiln, yaw, partialTick, poseStack, buffers, light);
        poseStack.popPose();
    }

    @Override
    protected int getBlockLightLevel(KilnEntity kiln, BlockPos pos) {
        return 10;
    }
}
