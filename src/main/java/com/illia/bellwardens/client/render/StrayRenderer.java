package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.folk.StrayEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Малює людину, що заблукала. */
final class StrayRenderer extends GeoEntityRenderer<StrayEntity> {
    StrayRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("stray"), true));
        shadowRadius = 0.45f;
    }
}
