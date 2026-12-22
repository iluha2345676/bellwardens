package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.folk.MuffledBellEntity;
import com.illia.bellwardens.entity.folk.ZoneProp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Малює речі тихої зони. Знята вовна зникає з дзвона шар за шаром. */
final class ZonePropRenderer<T extends ZoneProp> extends GeoEntityRenderer<T> {
    ZonePropRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id(name), false));
        shadowRadius = 0.5f;
    }

    @Override
    public void preRender(PoseStack poseStack, T prop, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int light, int overlay, int color) {
        super.preRender(poseStack, prop, model, buffers, buffer, isReRender, partialTick, light, overlay, color);
        if (prop instanceof MuffledBellEntity bell) {
            for (int layer = 1; layer <= MuffledBellEntity.LAYERS; layer++) {
                boolean hidden = layer > bell.wool();
                model.getBone("wool" + layer).ifPresent(bone -> bone.setHidden(hidden));
            }
        }
    }
}
