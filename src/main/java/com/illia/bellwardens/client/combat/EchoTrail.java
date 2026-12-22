package com.illia.bellwardens.client.combat;

import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.config.ClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Відлуння ривка: кілька патинових постатей, що тануть там, де гравець щойно був. */
public final class EchoTrail {
    private static final int RECORD_TICKS = 6;
    private static final int LIFE = 12;

    private record Echo(AbstractClientPlayer player, Vec3 position, float yaw, float walk, float walkSpeed, long born) {}

    /** Скільки тіків ще записувати постаті гравця. */
    private static final Map<Integer, Integer> RECORDING = new HashMap<>();
    private static final List<Echo> ECHOES = new ArrayList<>();

    private EchoTrail() {}

    public static void start(int entityId) {
        RECORDING.put(entityId, RECORD_TICKS);
    }

    public static void clear() {
        RECORDING.clear();
        ECHOES.clear();
    }

    public static void tick(Minecraft minecraft) {
        long now = minecraft.level.getGameTime();
        ECHOES.removeIf(echo -> now - echo.born >= LIFE || echo.born > now || echo.player.level() != minecraft.level);
        RECORDING.entrySet().removeIf(entry -> {
            int step = ClientConfig.QUALITY.get() == ClientConfig.Quality.LOW ? 3 : ClientConfig.QUALITY.get() == ClientConfig.Quality.MEDIUM ? 2 : 1;
            if (minecraft.level.getEntity(entry.getKey()) instanceof AbstractClientPlayer player && entry.getValue() % step == 0) {
                ECHOES.add(new Echo(player, player.position(), player.yBodyRot, player.walkAnimation.position(), player.walkAnimation.speed(), now));
            }
            entry.setValue(entry.getValue() - 1);
            return entry.getValue() <= 0;
        });
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ECHOES.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Echo echo : ECHOES) {
            // Від першої особи найближчі постаті закрили б увесь екран.
            if (!event.getCamera().isDetached() && echo.player == minecraft.player && echo.position.distanceToSqr(minecraft.player.position()) < 2) {
                continue;
            }
            float fade = 1 - (minecraft.level.getGameTime() - echo.born + partialTick) / LIFE;
            renderEcho(event.getPoseStack(), buffers, minecraft, echo, camera, Mth.clamp(fade, 0, 1));
        }
    }

    private static void renderEcho(PoseStack poseStack, MultiBufferSource.BufferSource buffers, Minecraft minecraft, Echo echo, Vec3 camera, float fade) {
        PlayerRenderer renderer = (PlayerRenderer) minecraft.getEntityRenderDispatcher().getRenderer(echo.player);
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        RenderType type = RenderType.entityTranslucentEmissive(renderer.getTextureLocation(echo.player));
        poseStack.pushPose();
        poseStack.translate(echo.position.x - camera.x, echo.position.y - camera.y, echo.position.z - camera.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - echo.yaw));
        poseStack.scale(-0.9375f, -0.9375f, 0.9375f);
        poseStack.translate(0, -1.501f, 0);
        model.attackTime = 0;
        model.setupAnim(echo.player, echo.walk, Math.min(1, echo.walkSpeed), 0, 0, 0);
        model.setAllVisible(true);
        model.renderToBuffer(poseStack, buffers.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, Shapes.alpha(0x6FD0B0, 0.55f * fade * fade));
        poseStack.popPose();
        buffers.endBatch(type);
    }
}
