package com.illia.bellwardens.client.render;

import com.illia.bellwardens.entity.expanse.ExpanseShellEntity;
import com.illia.bellwardens.expanse.Expanse;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Купол води, що стискається до дзвона. Форма є тілом обертання: профіль півкулі перетікає в профіль дзвона. */
final class ExpanseShellRenderer extends EntityRenderer<ExpanseShellEntity> {
    private static final int SEGMENTS = 32;
    private static final float[] BELL_RADIUS = {1.4f, 1.22f, 1.02f, 0.9f, 0.84f, 0.78f, 0.66f, 0.42f, 0};
    private static final float[] BELL_HEIGHT = {0, 0.2f, 0.6f, 1.1f, 1.6f, 2.1f, 2.55f, 2.85f, 2.95f};
    private static final int CRACKED = 0xE08040;

    ExpanseShellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ExpanseShellEntity shell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float age = shell.stateAge(partialTick);
        float time = shell.tickCount + partialTick;
        float dome = 1;
        float radius = shell.radius();
        float alpha = 0.7f;
        poseStack.pushPose();
        switch (shell.state()) {
            case GROWING -> {
                float t = Mth.clamp(age / (Expanse.UNFOLD_TICKS - 6), 0, 1);
                radius *= 1 - (1 - t) * (1 - t);
            }
            case SETTLED -> {
                float t = Mth.clamp(age / ExpanseShellEntity.SETTLE_TICKS, 0, 1);
                dome = 1 - t * t * (3 - 2 * t);
                poseStack.translate(0, 0.25f + 0.08f * Mth.sin(time * 0.07f), 0);
                poseStack.mulPose(Axis.ZP.rotationDegrees(3 * Mth.sin(time * 0.05f)));
                alpha = 0.85f;
            }
            case FADING -> {
                float t = Mth.clamp(age / ExpanseShellEntity.FADE_TICKS, 0, 1);
                dome = 0;
                alpha = 0.85f * (1 - t);
                poseStack.scale(1 + t, 1 - 0.7f * t, 1 + t);
            }
        }
        int color = WaterMesh.mix(CRACKED, shell.color(), shell.strength());
        VertexConsumer buffer = buffers.getBuffer(WaterMesh.RENDER_TYPE);
        PoseStack.Pose pose = poseStack.last();
        for (int ring = 0; ring < BELL_RADIUS.length - 1; ring++) {
            for (int i = 0; i < SEGMENTS; i++) {
                point(buffer, pose, ring, i, dome, radius, time, color, alpha);
                point(buffer, pose, ring, i + 1, dome, radius, time, color, alpha);
                point(buffer, pose, ring + 1, i + 1, dome, radius, time, color, alpha);
                point(buffer, pose, ring + 1, i, dome, radius, time, color, alpha);
            }
        }
        poseStack.popPose();
        super.render(shell, yaw, partialTick, poseStack, buffers, light);
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, int ring, int segment, float dome, float radius,
                              float time, int color, float alpha) {
        float up = (float) ring / (BELL_RADIUS.length - 1);
        float r = Mth.lerp(dome, BELL_RADIUS[ring], Mth.cos(up * Mth.HALF_PI) * radius);
        float y = Mth.lerp(dome, BELL_HEIGHT[ring], Mth.sin(up * Mth.HALF_PI) * radius);
        float angle = Mth.TWO_PI * (segment % SEGMENTS) / SEGMENTS;
        r *= 1 + 0.02f * Mth.sin(angle * 6 + time * 0.2f + up * 5);
        // Нижній край світлий, мов піна.
        int shade = ring == 0 ? 0xF4FBEF : WaterMesh.mix(0x0F3A44, color, 0.35f + 0.65f * (1 - up));
        WaterMesh.vertex(buffer, pose, Mth.cos(angle) * r, y, Mth.sin(angle) * r,
                (float) segment / SEGMENTS * 4, up * 2 - time * 0.01f, shade, alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(ExpanseShellEntity entity) {
        return WaterMesh.TEXTURE;
    }
}
