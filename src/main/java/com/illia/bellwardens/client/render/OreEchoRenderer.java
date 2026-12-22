package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Відгук руди на дзвін: коло звуку йде від дзвона, і кожна жила спалахує крізь камінь, щойно воно її торкнеться. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID, value = Dist.CLIENT)
public final class OreEchoRenderer {
    private static final int LIFE = 160;
    private static final float SPEED = 0.6f;
    private static List<BlockPos> ores = List.of();
    private static Vec3 bell = Vec3.ZERO;
    private static long startedAt = Long.MIN_VALUE / 2;

    private OreEchoRenderer() {}

    public static void show(BlockPos from, List<BlockPos> found) {
        bell = Vec3.atCenterOf(from);
        ores = found;
        startedAt = Minecraft.getInstance().level.getGameTime();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || minecraft.level == null || ores.isEmpty()) {
            return;
        }
        float age = minecraft.level.getGameTime() - startedAt + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (age < 0 || age > LIFE) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (BlockPos ore : ores) {
            float since = age - (float) Math.sqrt(ore.distToCenterSqr(bell)) / SPEED;
            if (since > 0) {
                float alpha = Math.min(1, since / 4) * Mth.clamp((LIFE - age) / 40, 0, 1) * (0.55f + 0.25f * Mth.sin(since * 0.35f));
                cube(buffer, event.getPoseStack().last().pose(), ore.getX() - camera.x, ore.getY() - camera.y, ore.getZ() - camera.z, alpha);
            }
        }
        MeshData mesh = buffer.build();
        if (mesh == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    /** Ребра куба товстими смужками: так видно форму жили, а не суцільну пляму. */
    private static void cube(BufferBuilder buffer, Matrix4f pose, double x, double y, double z, float alpha) {
        int color = (int) (alpha * 255) << 24 | 0xF0B04E;
        float w = 0.09f;
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                bar(buffer, pose, (float) x, (float) y + a, (float) z + b, 1, 0, 0, w, color);
                bar(buffer, pose, (float) x + a, (float) y, (float) z + b, 0, 1, 0, w, color);
                bar(buffer, pose, (float) x + a, (float) y + b, (float) z, 0, 0, 1, w, color);
            }
        }
    }

    private static void bar(BufferBuilder buffer, Matrix4f pose, float x, float y, float z, float dx, float dy, float dz, float w, int color) {
        for (int side = 0; side < 2; side++) {
            float ox = dx > 0 ? 0 : side == 0 ? w : 0;
            float oy = dy > 0 ? 0 : dx > 0 ? side == 0 ? w : 0 : side == 0 ? 0 : w;
            float oz = dz > 0 ? 0 : dx > 0 ? side == 0 ? 0 : w : side == 0 ? 0 : w;
            if (dy > 0) {
                oy = 0;
            }
            buffer.addVertex(pose, x - ox / 2, y - oy / 2, z - oz / 2).setColor(color);
            buffer.addVertex(pose, x + dx - ox / 2, y + dy - oy / 2, z + dz - oz / 2).setColor(color);
            buffer.addVertex(pose, x + dx + ox / 2, y + dy + oy / 2, z + dz + oz / 2).setColor(color);
            buffer.addVertex(pose, x + ox / 2, y + oy / 2, z + oz / 2).setColor(color);
        }
    }
}
