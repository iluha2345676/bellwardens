package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.DrownedBellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Напівпрозорий затонулий дзвін. Світиться сам, тому видно й у темряві. */
final class DrownedBellRenderer extends GeoEntityRenderer<DrownedBellEntity> {
    DrownedBellRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("drowned_bell")));
        withScale(2);
    }

    @Override
    public void render(DrownedBellEntity bell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-bell.getYRot()));
        super.render(bell, yaw, partialTick, poseStack, buffers, light);
        poseStack.popPose();
    }

    @Override
    public RenderType getRenderType(DrownedBellEntity bell, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    protected int getBlockLightLevel(DrownedBellEntity bell, BlockPos pos) {
        return 13;
    }
}
