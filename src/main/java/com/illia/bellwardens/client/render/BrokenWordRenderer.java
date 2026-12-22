package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/** Порушене слово: постать із берести й мотузок. Що більше його вислухано, то світлішим воно стає. */
final class BrokenWordRenderer extends GeoEntityRenderer<BrokenWordEntity> {
    BrokenWordRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("broken_word"), true));
        shadowRadius = 0.35f;
    }

    @Override
    public Color getRenderColor(BrokenWordEntity word, float partialTick, int packedLight) {
        float calm = word.isLeaving() ? 1 : word.heard();
        return Color.ofRGB(0.78f + 0.22f * calm, 0.74f + 0.24f * calm, 0.72f + 0.16f * calm);
    }

    @Override
    protected float getDeathMaxRotation(BrokenWordEntity word) {
        return 0;
    }
}
