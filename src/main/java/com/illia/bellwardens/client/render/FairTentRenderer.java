package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.boss.FairTentEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Намет Ярмарку під час гри. */
public final class FairTentRenderer extends GeoEntityRenderer<FairTentEntity> {
    FairTentRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("fair_tent"), false));
        shadowRadius = 1.3f;
    }
}
