package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.projectile.PlotEntity;
import java.util.Comparator;
import net.minecraft.client.player.LocalPlayer;

/** Знаходить розпочату ділянку гравця на клієнті. Власника клієнт не знає, тому рахує найближчу незамкнену. */
public final class ClientPlots {
    private static final double NEAR = 20;

    private ClientPlots() {}

    public static int marks(LocalPlayer player) {
        return player.clientLevel.getEntitiesOfClass(PlotEntity.class, player.getBoundingBox().inflate(NEAR), plot -> !plot.isClosed()).stream()
                .min(Comparator.comparingDouble(player::distanceToSqr)).map(PlotEntity::marks).orElse(0);
    }
}
