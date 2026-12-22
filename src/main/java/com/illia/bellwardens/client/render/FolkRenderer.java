package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.folk.FolkEntity;
import com.illia.bellwardens.entity.folk.FolkKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Малює людей, із якими можна поговорити. Для розмови їх видно ще й на екрані. */
public final class FolkRenderer extends GeoEntityRenderer<FolkEntity> {
    FolkRenderer(EntityRendererProvider.Context context, FolkKind kind) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id(kind.getSerializedName()), true));
        shadowRadius = 0.45f;
    }

    /** Ім'я над головою видно зблизька, щоб гравець знав, до кого підійти. */
    @Override
    public boolean shouldShowName(FolkEntity folk) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.screen == null && !minecraft.options.hideGui && minecraft.player != null && minecraft.player.distanceToSqr(folk) < 36;
    }
}
