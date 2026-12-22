package com.illia.bellwardens.client.render;

import com.illia.bellwardens.client.expanse.ClientExpanse;
import com.illia.bellwardens.entity.expanse.LightRayEntity;
import com.illia.bellwardens.technique.glass.WindowRhythm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Промінь між вікнами: спершу доріжка на підлозі біжить від вікна до вікна, а потім уздовж неї спалахує завіса світла. */
public final class LightRayRenderer extends EntityRenderer<LightRayEntity> {
    private static final int WARM = 0xFFD07A;
    private static final int WHITE = 0xFFF6DC;
    private static final float HALF_WIDTH = 1.1f;

    LightRayRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /**
     * Малює всі промені після напівпрозорих блоків: підлога тут скляна, і звичайна черга малювання сховала б світло під нею.
     */
    public static void renderAll(RenderLevelStageEvent event, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LightRayEntity ray) {
                PoseStack poseStack = event.getPoseStack();
                poseStack.pushPose();
                poseStack.translate(ray.getX() - camera.x, ray.getY() - camera.y, ray.getZ() - camera.z);
                draw(ray, partialTick, poseStack, buffers);
                poseStack.popPose();
            }
        }
        buffers.endBatch(Meshes.LIGHT);
    }

    private static void draw(LightRayEntity ray, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        List<Vec3> points = ray.points();
        VertexConsumer buffer = buffers.getBuffer(Meshes.LIGHT);
        PoseStack.Pose pose = poseStack.last();
        float charge = WindowRhythm.charge(ClientExpanse.age(partialTick));
        float fade = ray.hasFlashed() ? Mth.clamp(1 - ray.sinceFlash(partialTick) / LightRayEntity.FADE_TICKS, 0, 1) : 0;
        // За першу третину часу доріжка пробігає весь шлях.
        float reach = ray.hasFlashed() ? points.size() : charge * 3 * (points.size() - 1);
        for (int i = 0; i + 1 < points.size() && reach > i; i++) {
            Vec3 from = points.get(i);
            Vec3 to = from.lerp(points.get(i + 1), Math.min(1, reach - i));
            if (ray.hasFlashed()) {
                strip(buffer, pose, from, to, HALF_WIDTH * 1.3f, WHITE, 0.7f * fade);
                curtain(buffer, pose, from, to, 7, WHITE, 0.85f * fade);
            } else {
                strip(buffer, pose, from, to, HALF_WIDTH, WARM, 0.18f + 0.4f * charge * charge);
                strip(buffer, pose, from, to, 0.12f, WHITE, 0.6f);
                curtain(buffer, pose, from, to, 2.2f, WARM, 0.10f + 0.14f * charge);
            }
        }
    }

    /** Доріжка на підлозі: яскрава посередині, прозора з країв. */
    private static void strip(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, float half, int color, float alpha) {
        Vec3 way = to.subtract(from).normalize();
        for (int side = -1; side <= 1; side += 2) {
            float dx = (float) -way.z * half * side;
            float dz = (float) way.x * half * side;
            Meshes.glow(buffer, pose, (float) from.x, 0.04f, (float) from.z, color, alpha);
            Meshes.glow(buffer, pose, (float) to.x, 0.04f, (float) to.z, color, alpha);
            Meshes.glow(buffer, pose, (float) to.x + dx, 0.04f, (float) to.z + dz, color, alpha * 0.25f);
            Meshes.glow(buffer, pose, (float) from.x + dx, 0.04f, (float) from.z + dz, color, alpha * 0.25f);
        }
    }

    /** Завіса світла від підлоги вгору. */
    private static void curtain(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, float height, int color, float alpha) {
        Meshes.glow(buffer, pose, (float) from.x, 0, (float) from.z, color, alpha);
        Meshes.glow(buffer, pose, (float) to.x, 0, (float) to.z, color, alpha);
        Meshes.glow(buffer, pose, (float) to.x, height, (float) to.z, color, 0);
        Meshes.glow(buffer, pose, (float) from.x, height, (float) from.z, color, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(LightRayEntity entity) {
        return Meshes.GLASS;
    }
}
