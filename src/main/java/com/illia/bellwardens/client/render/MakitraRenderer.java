package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.construct.MakitraEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Макітра: сира сіра глина або рудий череп'яний виріб із білим розписом після випалу. */
final class MakitraRenderer extends GeoEntityRenderer<MakitraEntity> {
    private static final ResourceLocation FIRED = Bellwardens.id("textures/entity/makitra_fired.png");

    MakitraRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id("makitra")));
        shadowRadius = 0.5f;
    }

    @Override
    public ResourceLocation getTextureLocation(MakitraEntity makitra) {
        return makitra.isFired() ? FIRED : super.getTextureLocation(makitra);
    }
}
