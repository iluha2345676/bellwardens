package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.unheard.LighthouseEntity;
import com.illia.bellwardens.entity.unheard.Sense;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

/**
 * Малює всіх Нечутих. Хто не чує істоту, той бачить лише короткі спалахи обрису; що ближче дзвонар, то вона чіткіша.
 * Над заспокоєною істотою літера за літерою проступає її обіцянка, а тому, хто присів і придивився, видно її прохання.
 */
public final class UnheardRenderer extends GeoEntityRenderer<Unheard> {
    private static final double READ = 9;
    private static final int LINE = 150;
    private static final int LIGHT = 0xFFE7A0;
    private static final float BRIGHT = 0.3f;
    private static final int OUTLINE = 0xFF1E1A16;
    /** Кодекс малює істот як портрети: там вони завжди чіткі. */
    private static boolean portrait;

    UnheardRenderer(EntityRendererProvider.Context context, UnheardKind kind) {
        super(context, new DefaultedEntityGeoModel<>(Bellwardens.id(kind.getSerializedName()), true));
        shadowRadius = kind.width() * 0.5f;
        if (glows(kind)) {
            addRenderLayer(new AutoGlowingGeoLayer<>(this) {
                @Override
                public void render(PoseStack poseStack, Unheard unheard, BakedGeoModel model, RenderType type, MultiBufferSource buffers,
                                   VertexConsumer buffer, float partialTick, int light, int overlay) {
                    boolean cold = kind == UnheardKind.MATCH && unheard.gauge() > 0 || kind == UnheardKind.KETTLE && unheard.gauge() < 0.35f && !portrait
                            || kind == UnheardKind.WARDROBE && unheard.gauge() <= 0 && !portrait;
                    if (!cold && alpha(unheard, partialTick) > 0.8f) {
                        super.render(poseStack, unheard, model, type, buffers, buffer, partialTick, light, overlay);
                    }
                }
            });
        }
    }

    private static boolean glows(UnheardKind kind) {
        return switch (kind) {
            case MATCH, KETTLE, WARDROBE, LIGHTHOUSE, CHOIR -> true;
            default -> false;
        };
    }

    /** Виконує малювання портрета так, щоб істоту було видно повністю. */
    public static void asPortrait(Runnable drawing) {
        portrait = true;
        try {
            drawing.run();
        } finally {
            portrait = false;
        }
    }

    private static float alpha(Unheard unheard, float partialTick) {
        Player player = Minecraft.getInstance().player;
        if (portrait || player == null) {
            return 1;
        }
        float clarity = Sense.clarity(player, unheard);
        if (clarity >= 1) {
            return 1;
        }
        // Мерехтіння: на кілька тіків щосекунди обрис проступає, у кожної істоти у свій час.
        float time = unheard.tickCount + partialTick + unheard.getId() * 7.3f;
        float flash = Math.max(0, Mth.sin(time * 0.31f) * Mth.sin(time * 0.173f + 1.3f) - 0.35f) * 0.6f;
        return Mth.lerp(clarity, flash, 1);
    }

    @Override
    public RenderType getRenderType(Unheard unheard, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return alpha(unheard, partialTick) < 1 ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public Color getRenderColor(Unheard unheard, float partialTick, int packedLight) {
        float calm = unheard.isLeaving() || portrait ? 1 : unheard.isCalm() ? 0.6f + 0.4f * unheard.heard() : 0.35f;
        float red = 0.8f + 0.2f * calm;
        float green = 0.8f + 0.2f * calm;
        float blue = 0.82f + 0.14f * calm;
        if (unheard.kind() == UnheardKind.MATCH && unheard.gauge() > 0) {
            red = green = blue = 0.35f;
        } else if (unheard.kind() == UnheardKind.KETTLE) {
            green *= 1 - 0.4f * unheard.gauge();
            blue *= 1 - 0.55f * unheard.gauge();
        }
        return Color.ofRGBA(red, green, blue, alpha(unheard, partialTick));
    }

    @Override
    protected float getShadowRadius(Unheard unheard) {
        return alpha(unheard, 0) < 1 ? 0 : super.getShadowRadius(unheard);
    }

    @Override
    protected float getDeathMaxRotation(Unheard unheard) {
        return 0;
    }

    @Override
    public boolean shouldRender(Unheard unheard, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(unheard, frustum, x, y, z) || unheard.kind() == UnheardKind.LIGHTHOUSE && unheard.phase() != Unheard.Phase.NONE;
    }

    @Override
    public void render(Unheard unheard, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (alpha(unheard, partialTick) > 0.02f) {
            super.render(unheard, yaw, partialTick, poseStack, buffers, light);
        }
        if (portrait) {
            return;
        }
        if (unheard.kind() == UnheardKind.LIGHTHOUSE && unheard.phase() != Unheard.Phase.NONE) {
            beam(unheard, partialTick, poseStack, buffers);
        }
        renderWords(unheard, partialTick, poseStack, buffers);
    }

    /** Промінь маяка: під час замаху тонка нитка показує, звідки він почне, а далі суцільна смуга світла. */
    private static void beam(Unheard unheard, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        boolean sweeping = unheard.phase() == Unheard.Phase.ACT;
        float angle = unheard.gauge() + (sweeping ? Mth.TWO_PI / 50 * partialTick : 0);
        float dx = Mth.cos(angle);
        float dz = Mth.sin(angle);
        float half = sweeping ? 0.7f : 0.08f;
        float bottom = sweeping ? 1.55f : 2.1f;
        float top = sweeping ? 2.75f : 2.25f;
        float reach = (float) LighthouseEntity.REACH;
        VertexConsumer buffer = buffers.getBuffer(Meshes.LIGHT);
        PoseStack.Pose pose = poseStack.last();
        for (int side = -1; side <= 1; side += 2) {
            float ox = -dz * half * side;
            float oz = dx * half * side;
            wall(buffer, pose, ox * 0.5f, oz * 0.5f, dx * reach + ox, dz * reach + oz, bottom, top);
        }
        for (float y : new float[] {bottom, top}) {
            float ox = -dz * half;
            float oz = dx * half;
            Meshes.glow(buffer, pose, ox * 0.5f, y, oz * 0.5f, LIGHT, BRIGHT);
            Meshes.glow(buffer, pose, dx * reach + ox, y, dz * reach + oz, LIGHT, 0.06f);
            Meshes.glow(buffer, pose, dx * reach - ox, y, dz * reach - oz, LIGHT, 0.06f);
            Meshes.glow(buffer, pose, -ox * 0.5f, y, -oz * 0.5f, LIGHT, BRIGHT);
        }
    }

    private static void wall(VertexConsumer buffer, PoseStack.Pose pose, float x, float z, float farX, float farZ, float bottom, float top) {
        Meshes.glow(buffer, pose, x, bottom, z, LIGHT, BRIGHT);
        Meshes.glow(buffer, pose, farX, bottom, farZ, LIGHT, 0.06f);
        Meshes.glow(buffer, pose, farX, top, farZ, LIGHT, 0.06f);
        Meshes.glow(buffer, pose, x, top, z, LIGHT, BRIGHT);
    }

    private void renderWords(Unheard unheard, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || !unheard.isAlive() || player.distanceTo(unheard) > READ + unheard.getBbWidth()) {
            return;
        }
        UnheardKind kind = unheard.kind();
        Component text;
        int color;
        if (unheard.isCalm() || unheard.isLeaving()) {
            String promise = kind.promise().getString();
            int letters = unheard.isLeaving() ? promise.length() : Math.round(promise.length() * unheard.heard());
            text = letters == 0 ? Component.translatable("unheard.bellwardens.listen") : Component.literal(promise.substring(0, letters));
            color = letters == 0 ? 0xFFCFC6AE : 0xFFFFD79A;
        } else if (unheard.isHeardBy(player) && Sense.clarity(player, unheard) >= 1) {
            text = Component.translatable("unheard.bellwardens.asks", kind.request(), unheard.gifts(), kind.giftCount());
            color = 0xFFE9E0C8;
        } else {
            return;
        }
        List<FormattedCharSequence> lines = getFont().split(text, LINE);
        poseStack.pushPose();
        // Напис стоїть перед істотою, а не над високим дахом, де його не видно зблизька.
        Vec3 eye = player.getEyePosition(partialTick).subtract(unheard.getPosition(partialTick));
        Vec3 way = eye.multiply(1, 0, 1).normalize().scale(unheard.getBbWidth() * 0.7);
        poseStack.translate(way.x, Math.min(unheard.getBbHeight() + 0.45, eye.y + 0.7), way.z);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        poseStack.scale(0.022f, -0.022f, 0.022f);
        Matrix4f matrix = poseStack.last().pose();
        for (int i = 0; i < lines.size(); i++) {
            float x = -getFont().width(lines.get(i)) / 2f;
            float y = (i - lines.size()) * 10;
            getFont().drawInBatch8xOutline(lines.get(i), x, y, color, OUTLINE, matrix, buffers, LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
    }
}
