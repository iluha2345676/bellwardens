package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.construct.MailboxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Поштова скринька на ніжці. Сортувальні скриньки обширу мають ту саму модель, лише більшу. */
final class MailboxRenderer<T extends MailboxEntity> extends GeoEntityRenderer<T> {
    MailboxRenderer(EntityRendererProvider.Context context, float scale) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("mailbox")));
        withScale(scale);
    }

    @Override
    public void render(T box, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-box.getYRot()));
        super.render(box, yaw, partialTick, poseStack, buffers, light);
        poseStack.popPose();
    }

    @Override
    protected int getBlockLightLevel(T box, BlockPos pos) {
        return Math.max(9, super.getBlockLightLevel(box, pos));
    }
}
