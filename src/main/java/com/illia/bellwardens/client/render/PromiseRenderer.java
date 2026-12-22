package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.boss.ClassroomEntity;
import com.illia.bellwardens.entity.boss.FairEntity;
import com.illia.bellwardens.entity.boss.FieldWatchEntity;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.boss.SilentEntity;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Малює босів і те, що не вмістити в модель: світло ліхтаря, завдання на дошці й обірвану мотузку. */
public final class PromiseRenderer extends GeoEntityRenderer<GreatPromise> {
    private static final int LAMP = 0xFFD98A;
    private static final int SEGMENTS = 10;
    /** Кодекс малює босів як портрети: без світла й написів. */
    private static boolean portrait;

    PromiseRenderer(EntityRendererProvider.Context context, PromiseKind kind) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id(kind.getSerializedName()), false));
        shadowRadius = kind.width() * 0.6f;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    public static void asPortrait(Runnable drawing) {
        portrait = true;
        try {
            drawing.run();
        } finally {
            portrait = false;
        }
    }

    @Override
    public RenderType getRenderType(GreatPromise boss, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    protected float getDeathMaxRotation(GreatPromise boss) {
        return 0;
    }

    @Override
    public boolean shouldRender(GreatPromise boss, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(boss, frustum, x, y, z) || boss instanceof FieldWatchEntity || boss instanceof SilentEntity;
    }

    @Override
    public void render(GreatPromise boss, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (!portrait && boss instanceof FairEntity fair && fair.isHiding()) {
            return;
        }
        super.render(boss, yaw, partialTick, poseStack, buffers, light);
        if (portrait || !boss.isAlive()) {
            return;
        }
        if (boss instanceof FieldWatchEntity watch && !watch.isStunned() && !watch.isGathering()) {
            cone(watch, watch.beam(partialTick), partialTick, poseStack, buffers);
            if (watch.isDouble()) {
                cone(watch, watch.beam(partialTick) + Mth.PI, partialTick, poseStack, buffers);
            }
        } else if (boss instanceof ClassroomEntity classroom && classroom.isAsking()) {
            chalk(classroom, partialTick, poseStack, buffers);
        } else if (boss instanceof SilentEntity && boss.stage() == GreatPromise.Stage.ACT && boss.move().equals("lash")) {
            rope(boss, partialTick, poseStack, buffers, light);
        }
    }

    /** Світло ліхтаря лежить на землі клином: де воно закінчується, там Сторож уже не бачить. */
    private static void cone(FieldWatchEntity watch, float angle, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        VertexConsumer buffer = buffers.getBuffer(Meshes.LIGHT);
        PoseStack.Pose pose = poseStack.last();
        float half = watch.isOnRound() ? FieldWatchEntity.CONE * 0.5f : FieldWatchEntity.CONE;
        float reach = (float) FieldWatchEntity.SIGHT + (watch.isOnRound() ? 8 : 0);
        // На Ниві світло лягає поверх колосся, інакше його не було б видно.
        float ground = ExpanseDimension.is(watch.level()) ? 0.98f : 0.08f;
        float pulse = (watch.isOnRound() ? 0.42f : 0.26f) + 0.03f * Mth.sin((watch.tickCount + partialTick) * 0.3f);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = angle + half * (2f * i / SEGMENTS - 1);
            float b = angle + half * (2f * (i + 1) / SEGMENTS - 1);
            for (int ring = 0; ring < 4; ring++) {
                float near = Math.max(1, reach * ring / 4);
                float far = reach * (ring + 1) / 4;
                float first = pulse * (1 - 0.2f * ring);
                float second = ring == 3 ? pulse * 0.25f : pulse * (1 - 0.2f * (ring + 1));
                Meshes.glow(buffer, pose, Mth.cos(a) * near, ground, Mth.sin(a) * near, LAMP, first);
                Meshes.glow(buffer, pose, Mth.cos(b) * near, ground, Mth.sin(b) * near, LAMP, first);
                Meshes.glow(buffer, pose, Mth.cos(b) * far, ground, Mth.sin(b) * far, LAMP, second);
                Meshes.glow(buffer, pose, Mth.cos(a) * far, ground, Mth.sin(a) * far, LAMP, second);
            }
        }
    }

    /** Завдання крейдою просто на дошці. */
    private void chalk(ClassroomEntity classroom, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        List<FormattedCharSequence> lines = getFont().split(classroom.hint(), 92);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, classroom.yBodyRotO, classroom.yBodyRot)));
        poseStack.translate(0, 2.55, 0.42);
        poseStack.scale(0.024f, -0.024f, 0.024f);
        Matrix4f matrix = poseStack.last().pose();
        for (int i = 0; i < lines.size(); i++) {
            getFont().drawInBatch(lines.get(i), -getFont().width(lines.get(i)) / 2f, (i - lines.size() / 2f) * 10, 0xFFF4F4EC, false, matrix, buffers,
                    Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
    }

    /** Мотузка, що замітає площу над самою землею. */
    private static void rope(GreatPromise boss, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float angle = boss.gauge() + Mth.TWO_PI / 36 * partialTick;
        Vec3 end = new Vec3(Mth.cos(angle) * 11, 0.35, Mth.sin(angle) * 11);
        Vec3 bend = new Vec3(Mth.cos(angle - 0.18f) * 6, 0.5, Mth.sin(angle - 0.18f) * 6);
        VertexConsumer buffer = buffers.getBuffer(RopeMesh.TYPE);
        RopeMesh.draw(buffer, poseStack.last(), new Vec3(0, 2.6, 0), bend, 0.4, 0.13f, light);
        RopeMesh.draw(buffer, poseStack.last(), bend, end, 0, 0.13f, light);
        RopeMesh.draw(buffer, poseStack.last(), end, end.add(Mth.cos(angle) * 0.6, 0, Mth.sin(angle) * 0.6), 0, 0.3f, light);
    }
}
