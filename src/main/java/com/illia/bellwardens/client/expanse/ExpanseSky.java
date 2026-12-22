package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/** Небо й туман виміру обширів. Одне небо має три вигляди, а під час зіткнення показує обидва простори разом. */
public final class ExpanseSky extends DimensionSpecialEffects {
    private static final float SIZE = 100;
    /** Вісім вершин куба по чотири на кожну грань. */
    private static final int[][] FACES = {
            {0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    public ExpanseSky() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera,
                             Matrix4f projection, boolean isFoggy, Runnable setupFog) {
        ShaderInstance shader = ModShaders.expanseSky();
        shader.safeGetUniform("Time").set(ModShaders.seconds());
        shader.safeGetUniform("Kind").set((float) ClientExpanse.view().kind());
        shader.safeGetUniform("RivalKind").set((float) ClientExpanse.rivalView().kind());
        shader.safeGetUniform("Mood").set(ClientExpanse.mood(partialTick));
        shader.safeGetUniform("Balance").set(ClientExpanse.isClash() ? ClientExpanse.balance(partialTick) : -1f);
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int[] face : FACES) {
            for (int corner : face) {
                buffer.addVertex(modelView, (corner & 1) == 0 ? -SIZE : SIZE, (corner & 2) == 0 ? -SIZE : SIZE,
                        (corner & 4) == 0 ? -SIZE : SIZE);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    public static void setupFog(ViewportEvent.RenderFog event) {
        if (isActive() && event.getType() == FogType.NONE) {
            ExpanseView.Fog fog = fog(event);
            event.setNearPlaneDistance(fog.near());
            event.setFarPlaneDistance(fog.far());
            event.setCanceled(true);
        }
    }

    public static void tintFog(ViewportEvent.ComputeFogColor event) {
        if (isActive()) {
            ExpanseView.Fog fog = fog(event);
            event.setRed(fog.red());
            event.setGreen(fog.green());
            event.setBlue(fog.blue());
        }
    }

    private static ExpanseView.Fog fog(ViewportEvent event) {
        return ClientExpanse.view().fog(ClientExpanse.mood((float) event.getPartialTick()));
    }

    private static boolean isActive() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null && ExpanseDimension.is(minecraft.level);
    }
}
