package com.illia.bellwardens.client.anim;

import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.client.ClientAuras;
import com.illia.bellwardens.client.aura.PalmRings;
import com.illia.bellwardens.client.render.WaterMesh;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.network.CastPayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.technique.Attunement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** Жести рук під час здібностей: власні руки від першої особи й поза моделі для всіх інших. */
public final class HandGestures {
    private static final int FOLLOW_THROUGH = 9;

    private record Active(Gesture gesture, long startedAt, int castTime) {
        /** Після жесту обширу руки лишаються розкритими, доки камера облітає гравця. */
        private int followThrough() {
            return gesture == Gesture.LISTEN ? Expanse.UNFOLD_TICKS + 10 : FOLLOW_THROUGH;
        }

        /** Час жесту: від 0 до 1 замах, від 1 до 2 завершення. */
        float phase(long gameTime, float partialTick) {
            float age = gameTime - startedAt + partialTick;
            int windUp = Math.max(castTime, 3);
            return age < windUp ? age / windUp : 1 + (age - windUp) / followThrough();
        }
    }

    /** Зсув руки від першої особи: у бік, угору, вперед та нахил у градусах. */
    private record Pose(float out, float up, float forward, float tilt) {
        Pose lerp(Pose to, float t) {
            return new Pose(Mth.lerp(t, out, to.out), Mth.lerp(t, up, to.up),
                    Mth.lerp(t, forward, to.forward), Mth.lerp(t, tilt, to.tilt));
        }

        Pose shift(Vector3f by) {
            return new Pose(out + by.x, up + by.y, forward + by.z, tilt);
        }
    }

    private static final Pose REST = new Pose(0, -0.5f, 0, 0);
    private static final Map<Integer, Active> ACTIVE = new HashMap<>();

    private HandGestures() {}

    public static void start(CastPayload cast) {
        Minecraft minecraft = Minecraft.getInstance();
        if (cast.castTime() == CastPayload.CANCEL) {
            ACTIVE.remove(cast.entityId());
        } else if (minecraft.level != null) {
            ACTIVE.put(cast.entityId(), new Active(cast.gesture(), minecraft.level.getGameTime(), cast.castTime()));
        }
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            ACTIVE.clear();
        } else {
            ACTIVE.values().removeIf(active -> active.phase(minecraft.level.getGameTime(), 0) >= 2);
        }
    }

    /** Частка завершеного замаху власного гравця або -1, якщо він нічого не починав. */
    public static float ownProgress(float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        Active active = minecraft.player == null ? null : ACTIVE.get(minecraft.player.getId());
        if (active == null || active.castTime < 5 || active.gesture == Gesture.BREATHE) {
            return -1;
        }
        float phase = active.phase(minecraft.level.getGameTime(), partialTick);
        return phase < 1 ? phase : -1;
    }

    /** Чи власний гравець довів жест до кінця, а не урвав його. */
    public static boolean isReleased() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && phase(minecraft.player.getId(), 0) >= 1;
    }

    /** Чи тримає власний гравець жест обширу. */
    public static boolean isListening() {
        Minecraft minecraft = Minecraft.getInstance();
        Active active = minecraft.player == null ? null : ACTIVE.get(minecraft.player.getId());
        return active != null && active.gesture == Gesture.LISTEN && active.phase(minecraft.level.getGameTime(), 0) < 1;
    }

    /** Час жесту будь-якого гравця: до 1 замах, до 2 завершення. Від'ємний, якщо жесту немає. */
    public static float phase(int entityId, float partialTick) {
        Active active = ACTIVE.isEmpty() ? null : ACTIVE.get(entityId);
        Minecraft minecraft = Minecraft.getInstance();
        return active == null || minecraft.level == null ? -1 : active.phase(minecraft.level.getGameTime(), partialTick);
    }

    /** Колір кіл навколо долонь: лад гравця, підсвітлений бурштином. Чужий лад відомий з його аури. */
    public static int color(AbstractClientPlayer player) {
        ClientAuras.Aura aura = ClientAuras.active().get(player.getId());
        Attunement attunement = player == Minecraft.getInstance().player ? WardenData.get(player).attunement()
                : aura == null ? null : aura.state().attunement().orElse(null);
        return attunement == null ? RingOptions.AMBER : WaterMesh.mix(attunement.color(), 0xFFE2B0, 0.4f);
    }

    // --- Від першої особи ---

    public static void renderFirstPerson(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        Active active = minecraft.player == null ? null : ACTIVE.get(minecraft.player.getId());
        if (active == null || minecraft.player.isInvisible()) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            float phase = active.phase(minecraft.level.getGameTime(), event.getPartialTick());
            renderArm(event, minecraft.player, 1, pose(active.gesture, true, phase), phase);
            renderArm(event, minecraft.player, -1, pose(active.gesture, false, phase), phase);
        }
    }

    private static void renderArm(RenderHandEvent event, AbstractClientPlayer player, int side, Pose arm, float phase) {
        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(side * (0.64f + arm.out), -0.6f + arm.up, -0.72f - arm.forward);
        poseStack.mulPose(Axis.XP.rotationDegrees(arm.tilt));
        // Далі той самий ланцюжок поворотів, яким гра ставить порожню руку перед камерою.
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 45));
        poseStack.translate(side * -1f, 3.6f, 3.5f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 120));
        poseStack.mulPose(Axis.XP.rotationDegrees(200));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -135));
        poseStack.translate(side * 5.6f, 0, 0);
        if (side > 0) {
            renderer.renderRightHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player);
        } else {
            renderer.renderLeftHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player);
        }
        if (ClientConfig.AURAS.get()) {
            // Плече моделі руки стоїть за п'ять пікселів убік і два вниз від початку координат.
            poseStack.translate(side * -0.3125f, 0.125f, 0);
            PalmRings.draw(poseStack, event.getMultiBufferSource(), side * -0.0625f, phase, color(player), ModShaders.seconds());
        }
        poseStack.popPose();
    }

    private static Pose pose(Gesture gesture, boolean right, float phase) {
        Pose raised = switch (gesture) {
            case STOMP -> new Pose(-0.15f, 0.35f, 0.1f, 25);
            case SWEEP -> new Pose(-0.45f, 0.15f, 0.25f, 0);
            case THROW -> right ? new Pose(0.1f, 0.45f, -0.25f, 45) : new Pose(-0.2f, 0.05f, 0.3f, 0);
            case TOLL -> new Pose(-0.4f, 0.6f, 0.15f, 30);
            case PRESS -> new Pose(-0.35f, 0.2f, 0.15f, 10);
            case LISTEN -> right ? new Pose(-0.3f, 0.3f, 0.45f, 5) : new Pose(0.2f, 0.32f, 0.05f, 35);
            case BREATHE -> right ? new Pose(-0.42f, 0.5f, 0.1f, 20) : new Pose(-0.15f, 0.2f, 0, 0);
            case FLICK -> new Pose(-0.5f, 0.3f, -0.05f, 20);
            case BLOW -> new Pose(-0.52f, 0.42f, 0.2f, 15);
            case FRAME -> new Pose(-0.3f, 0.42f, 0.35f, 5);
            case RIM -> right ? new Pose(-0.42f, 0.42f, 0.3f, 10) : new Pose(-0.4f, 0.12f, 0.25f, 0);
            case KNEAD -> new Pose(-0.4f, 0.15f, 0.2f, 5);
            case LOB -> new Pose(-0.4f, -0.15f, 0, -25);
            case SPIN -> new Pose(-0.42f, 0, 0.3f, -5);
            case STOKE -> right ? new Pose(0.1f, 0.05f, -0.3f, 10) : new Pose(-0.35f, 0.55f, 0.1f, 25);
            case TWIRL -> right ? new Pose(-0.05f, 0.7f, 0, 40) : new Pose(-0.3f, 0.05f, 0.2f, 0);
            case STRETCH -> new Pose(-0.52f, 0.25f, 0.25f, 5);
            case REEL -> new Pose(-0.42f, 0.55f, 0.25f, 25);
            case FLING -> right ? new Pose(0.05f, 0.3f, -0.3f, 30) : new Pose(-0.75f, 0.35f, -0.1f, 25);
            case CINCH -> new Pose(-0.75f, 0.25f, 0.25f, 0);
            case DEAL -> right ? new Pose(-0.55f, 0.25f, 0.15f, 5) : new Pose(-0.4f, 0.1f, 0.2f, 0);
            case STAMP -> right ? new Pose(-0.35f, 0.65f, 0.1f, 40) : new Pose(-0.4f, 0, 0.25f, 0);
            case DISPATCH -> new Pose(-0.4f, 0.2f, -0.2f, 10);
            case HEAVE -> new Pose(-0.35f, 0.7f, -0.2f, 45);
            case SEAL -> right ? new Pose(-0.72f, 0.35f, 0.05f, 15) : new Pose(-0.6f, 0.22f, 0.12f, 15);
            case ROLL -> right ? new Pose(0.05f, -0.1f, -0.35f, -20) : new Pose(-0.1f, 0.05f, 0.1f, 0);
            case SWAY -> right ? new Pose(-0.4f, 0.35f, 0.3f, 10) : new Pose(-0.1f, -0.2f, 0, 0);
            case OIL -> right ? new Pose(-0.45f, 0.5f, 0.15f, 35) : new Pose(-0.4f, 0.02f, 0.25f, 0);
            case LAUNCH -> right ? new Pose(-0.5f, 0.28f, 0.2f, 5) : new Pose(-0.42f, 0.1f, 0.25f, 0);
            case SET -> new Pose(-0.45f, 0.25f, 0.25f, 5);
            case POINT -> right ? new Pose(-0.15f, 0.35f, -0.1f, 25) : new Pose(-0.1f, -0.1f, 0, 0);
            case PUMP -> new Pose(-0.3f, 0.18f, 0.3f, 0);
            case SMEAR -> right ? new Pose(-0.62f, 0.3f, 0.2f, 10) : new Pose(-0.45f, 0.15f, 0.25f, 0);
            case GATHER -> new Pose(-0.5f, 0.1f, 0.3f, -10);
            case SCATTER -> new Pose(-0.55f, 0.3f, 0, 15);
            case TRACE -> right ? new Pose(-0.25f, 0.4f, 0.35f, 15) : new Pose(-0.1f, -0.1f, 0, 0);
            case HANG -> new Pose(-0.2f, 0.45f, 0.1f, 25);
            case EXHALE -> new Pose(-0.58f, 0.42f, 0, 5);
            case WHIRL -> new Pose(-0.25f, 0.25f, 0.25f, 0);
            case CLEAVE -> new Pose(-0.45f, 0.75f, -0.15f, 45);
            case BECKON -> right ? new Pose(-0.1f, 0.25f, -0.25f, 10) : new Pose(-0.1f, -0.1f, 0, 0);
            case HOIST -> new Pose(0.15f, 0.65f, 0.15f, 30);
            case GRATE -> new Pose(-0.52f, 0.22f, 0.25f, 0);
            case CRANK -> right ? new Pose(-0.3f, 0.2f, 0.3f, 0) : new Pose(-0.45f, 0, 0.3f, -5);
            case HOOK -> right ? new Pose(-0.25f, -0.05f, 0.5f, -15) : new Pose(-0.1f, -0.2f, 0, 0);
            case BUNDLE -> new Pose(-0.5f, 0.18f, 0.2f, 0);
            case TIPTOE -> right ? new Pose(-0.48f, 0.3f, 0.3f, -5) : new Pose(-0.4f, 0.05f, 0.3f, 0);
            case DRAPE -> new Pose(-0.1f, 0.75f, -0.1f, 45);
            case SLIP -> right ? new Pose(-0.55f, 0.1f, 0.35f, 5) : new Pose(0.1f, -0.1f, -0.2f, 0);
            case MUTE -> new Pose(-0.3f, 0.65f, 0.35f, 20);
        };
        Pose released = switch (gesture) {
            case STOMP -> new Pose(-0.1f, -0.25f, 0.2f, -25);
            case SWEEP -> new Pose(0.35f, 0.1f, 0.35f, 0);
            case THROW -> right ? new Pose(-0.35f, 0.05f, 0.6f, -20) : new Pose(0.1f, -0.2f, 0, 0);
            case TOLL -> new Pose(-0.35f, -0.3f, 0.1f, -20);
            case PRESS -> new Pose(0.25f, -0.15f, 0.4f, -10);
            case LISTEN -> new Pose(0.5f, 0.25f, 0.2f, 15);
            case BREATHE -> new Pose(0.1f, -0.15f, 0.2f, -10);
            case FLICK -> new Pose(0.35f, 0.2f, 0.45f, -10);
            case BLOW -> new Pose(-0.45f, 0.3f, 0.5f, -5);
            case FRAME -> new Pose(0.05f, 0.3f, 0.5f, 0);
            case RIM -> right ? new Pose(0.1f, 0.6f, 0.15f, 25) : new Pose(-0.3f, 0.2f, 0.3f, 0);
            case KNEAD -> new Pose(-0.1f, 0.3f, 0.4f, 10);
            case LOB -> new Pose(-0.35f, 0.5f, 0.5f, 20);
            case SPIN -> new Pose(-0.35f, 0.5f, 0.35f, 15);
            case STOKE -> right ? new Pose(-0.35f, 0.05f, 0.65f, -15) : new Pose(-0.1f, 0.45f, 0.1f, 20);
            case TWIRL -> right ? new Pose(-0.3f, 0.2f, 0.65f, -15) : new Pose(-0.3f, 0.1f, 0.25f, 0);
            case STRETCH -> new Pose(0.4f, 0.2f, 0.3f, 0);
            case REEL -> new Pose(-0.4f, -0.1f, 0.05f, -10);
            case FLING -> new Pose(-0.2f, 0.3f, 0.65f, -10);
            case CINCH -> new Pose(0.35f, 0.15f, 0.1f, 5);
            case DEAL -> right ? new Pose(0.3f, 0.3f, 0.5f, -5) : new Pose(-0.35f, 0.1f, 0.2f, 0);
            case STAMP -> right ? new Pose(-0.38f, 0.02f, 0.25f, -15) : new Pose(-0.4f, -0.05f, 0.25f, 0);
            case DISPATCH -> new Pose(-0.35f, 0.25f, 0.7f, -5);
            case HEAVE -> new Pose(-0.3f, 0.1f, 0.6f, -20);
            case SEAL -> new Pose(0.1f, 0.2f, 0.25f, 5);
            case ROLL -> right ? new Pose(-0.25f, -0.2f, 0.65f, -25) : new Pose(0.05f, -0.1f, 0, 0);
            case SWAY -> right ? new Pose(-0.3f, -0.05f, 0.4f, -10) : new Pose(-0.1f, -0.2f, 0, 0);
            case OIL -> right ? new Pose(-0.2f, 0.25f, 0.2f, 0) : new Pose(0.1f, 0.2f, 0.3f, 0);
            case LAUNCH -> right ? new Pose(0.1f, 0.1f, 0.1f, 0) : new Pose(-0.3f, 0.65f, 0.35f, 25);
            case SET -> new Pose(-0.35f, -0.2f, 0.45f, -20);
            case POINT -> right ? new Pose(-0.3f, 0.25f, 0.7f, -5) : new Pose(-0.1f, -0.15f, 0, 0);
            case PUMP -> new Pose(-0.5f, 0.2f, 0.5f, -5);
            case SMEAR -> right ? new Pose(0.05f, 0.3f, 0.35f, 0) : new Pose(-0.35f, 0.25f, 0.3f, 5);
            case GATHER -> new Pose(-0.45f, 0.4f, 0.1f, 15);
            case SCATTER -> new Pose(0.5f, 0.45f, 0.35f, 10);
            case TRACE -> right ? new Pose(-0.35f, 0.05f, 0.75f, -10) : new Pose(-0.05f, -0.15f, 0, 0);
            case HANG -> new Pose(0.05f, 0.8f, 0.2f, 40);
            case EXHALE -> new Pose(-0.3f, 0.2f, 0.6f, -5);
            case WHIRL -> new Pose(-0.35f, 0.2f, 0.75f, 0);
            case CLEAVE -> new Pose(-0.45f, -0.25f, 0.6f, -40);
            case BECKON -> right ? new Pose(-0.35f, 0.1f, 0.05f, 0) : new Pose(-0.1f, -0.1f, 0, 0);
            case HOIST -> new Pose(0.1f, -0.15f, 0.45f, -20);
            case GRATE -> new Pose(-0.25f, 0.2f, 0.7f, 10);
            case CRANK -> right ? new Pose(-0.1f, 0, 0.55f, -10) : new Pose(-0.4f, 0.05f, 0.35f, 0);
            case HOOK -> right ? new Pose(-0.35f, 0.7f, 0.25f, 35) : new Pose(-0.1f, -0.15f, 0, 0);
            case BUNDLE -> new Pose(-0.4f, 0.25f, 0.75f, -10);
            case TIPTOE -> right ? new Pose(-0.2f, 0.25f, 0.75f, -10) : new Pose(-0.35f, 0.05f, 0.35f, 0);
            case DRAPE -> new Pose(0.3f, -0.05f, 0.3f, -10);
            case SLIP -> right ? new Pose(0.1f, -0.1f, -0.2f, 0) : new Pose(-0.55f, 0.1f, 0.35f, 5);
            case MUTE -> new Pose(-0.42f, 0, 0.4f, -10);
        };
        if (phase < 1) {
            // Замах швидко займає позу, а далі рука робить дрібну роботу: водить, місить, крутить.
            Pose busy = isBusy(gesture) ? raised.shift(work(gesture, right, phase)) : raised;
            return REST.lerp(busy, ease(isBusy(gesture) ? Math.min(1, phase * 2.5f) : phase));
        }
        float after = phase - 1;
        return after < 0.4f ? raised.lerp(released, ease(after / 0.4f)) : released.lerp(REST, ease((after - 0.4f) / 0.6f));
    }

    private static boolean isBusy(Gesture gesture) {
        return gesture == Gesture.RIM || gesture == Gesture.KNEAD || gesture == Gesture.SPIN
                || gesture == Gesture.TWIRL || gesture == Gesture.REEL || gesture == Gesture.SWAY
                || gesture == Gesture.LAUNCH || gesture == Gesture.SET || gesture == Gesture.PUMP || gesture == Gesture.SMEAR
                || gesture == Gesture.TRACE || gesture == Gesture.WHIRL || gesture == Gesture.GRATE || gesture == Gesture.CRANK
                || gesture == Gesture.BUNDLE || gesture == Gesture.TIPTOE;
    }

    /** Дрібний рух пальців під час замаху: x убік, y угору, z уперед. */
    private static Vector3f work(Gesture gesture, boolean right, float phase) {
        float turn = phase * Mth.TWO_PI * 2;
        return switch (gesture) {
            case RIM -> right ? new Vector3f(0.09f * Mth.cos(turn), 0, 0.09f * Mth.sin(turn)) : new Vector3f();
            case KNEAD -> new Vector3f(0, 0.12f * Mth.sin(turn * 1.5f + (right ? 0 : Mth.PI)), 0.05f * Mth.cos(turn * 1.5f));
            case SPIN -> new Vector3f(0.03f * Mth.sin(turn * 2), 0.25f * phase, 0);
            case TWIRL -> right ? new Vector3f(0.16f * Mth.cos(turn * 1.5f), 0, 0.16f * Mth.sin(turn * 1.5f)) : new Vector3f();
            case REEL -> new Vector3f(0, 0.22f * Mth.sin(turn + (right ? 0 : Mth.PI)), 0);
            case SWAY -> right ? new Vector3f(0.22f * Mth.sin(turn), 0.05f * Mth.cos(turn * 2), 0) : new Vector3f();
            case LAUNCH -> right ? new Vector3f(0.05f * Mth.cos(turn * 2), 0.05f * Mth.sin(turn * 2), 0) : new Vector3f();
            case SET -> new Vector3f(0.06f * Mth.cos(turn), (right ? 0.1f : -0.1f) * Mth.sin(turn), 0);
            case PUMP -> new Vector3f(0.12f * Mth.sin(turn * 1.5f), 0, 0);
            case SMEAR -> right ? new Vector3f(0.25f * phase, 0.03f * Mth.sin(turn * 2), 0) : new Vector3f();
            case TRACE -> right ? new Vector3f(0.12f * (1 - phase * 0.7f) * Mth.cos(turn * 1.5f), 0.12f * (1 - phase * 0.7f) * Mth.sin(turn * 1.5f), 0) : new Vector3f();
            case WHIRL -> new Vector3f(0.14f * Mth.cos(turn * 1.5f), (right ? 0.14f : -0.14f) * Mth.sin(turn * 1.5f), 0);
            case GRATE -> new Vector3f(0, 0, (right ? 0.1f : -0.1f) * Mth.sin(turn * 3));
            case CRANK -> right ? new Vector3f(0.06f * Mth.cos(turn * 2), 0.14f * Mth.sin(turn * 2), 0.1f * Mth.cos(turn * 2)) : new Vector3f();
            case BUNDLE -> new Vector3f(0, (right ? 0.08f : -0.08f) * Mth.sin(turn * 2), 0.05f * Mth.cos(turn * 2));
            case TIPTOE -> right ? new Vector3f(0.18f * phase, 0.05f * Math.abs(Mth.sin(turn * 2)), 0) : new Vector3f();
            default -> new Vector3f();
        };
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    // --- Від третьої особи ---

    /** Викликається з HumanoidModelMixin після стандартної пози. */
    public static void poseModel(LivingEntity entity, HumanoidModel<?> model) {
        Active active = ACTIVE.isEmpty() ? null : ACTIVE.get(entity.getId());
        if (active == null) {
            return;
        }
        float phase = active.phase(entity.level().getGameTime(),
                Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
        float weight = phase < 1 ? ease(phase) : ease(Mth.clamp(2 - phase, 0, 1));
        float swing = phase < 1 ? 0 : ease(Mth.clamp((phase - 1) / 0.4f, 0, 1));
        for (int side = -1; side <= 1; side += 2) {
            Vector3f work = phase < 1 ? work(active.gesture, side > 0, phase) : new Vector3f();
            // Кути плеча в радіанах: нахил уперед (від'ємний піднімає руку) та відведення вбік.
            float pitch = switch (active.gesture) {
                case STOMP -> Mth.lerp(swing, -2.2f, -0.6f);
                case SWEEP -> -1.5f;
                case THROW -> side > 0 ? Mth.lerp(swing, -3.0f, -0.9f) : -1.2f;
                case TOLL -> Mth.lerp(swing, -2.9f, -1.0f);
                case PRESS -> Mth.lerp(swing, -1.3f, -0.9f);
                case LISTEN -> Mth.lerp(swing, side > 0 ? -1.4f : -2.5f, -1.5f);
                case BREATHE -> side > 0 ? Mth.lerp(swing, -1.15f, -0.3f) : -0.35f;
                case FLICK -> Mth.lerp(swing, -1.7f, -1.4f);
                case BLOW -> Mth.lerp(swing, -1.95f, -1.6f);
                case FRAME -> -1.65f;
                case RIM -> (side > 0 ? Mth.lerp(swing, -1.5f, -2.1f) : -1.15f) + work.z;
                case KNEAD -> Mth.lerp(swing, -0.95f, -1.4f) - work.y * 2;
                case LOB -> Mth.lerp(swing, -0.2f, -2.0f);
                case SPIN -> Mth.lerp(swing, -0.9f, -1.7f) - work.y;
                case STOKE -> side > 0 ? Mth.lerp(swing, 0.3f, -1.4f) : -2.1f;
                case TWIRL -> side > 0 ? Mth.lerp(swing, -2.9f, -1.4f) + work.z : -0.9f;
                case STRETCH -> -1.4f;
                case REEL -> Mth.lerp(swing, -2.4f, -0.8f) - work.y;
                case FLING -> Mth.lerp(swing, -2.3f, -1.3f);
                case CINCH -> Mth.lerp(swing, -1.4f, -1.2f);
                case DEAL -> side > 0 ? Mth.lerp(swing, -1.2f, -1.6f) : -1.0f;
                case STAMP -> side > 0 ? Mth.lerp(swing, -2.6f, -0.9f) : -1.0f;
                case DISPATCH -> Mth.lerp(swing, -1.0f, -1.6f);
                case HEAVE -> Mth.lerp(swing, -2.9f, -1.2f);
                case SEAL -> Mth.lerp(swing, -1.3f, -1.1f);
                case ROLL -> side > 0 ? Mth.lerp(swing, 0.8f, -0.9f) : -0.3f;
                case SWAY -> side > 0 ? Mth.lerp(swing, -1.5f, -0.6f) : -0.2f;
                case OIL -> side > 0 ? Mth.lerp(swing, -2.0f, -1.3f) : -1.1f;
                case LAUNCH -> side > 0 ? -1.2f : Mth.lerp(swing, -1.2f, -2.6f);
                case SET -> Mth.lerp(swing, -1.4f, -0.7f);
                case POINT -> side > 0 ? Mth.lerp(swing, -2.2f, -1.55f) : -0.2f;
                case PUMP -> -1.2f;
                case SMEAR -> side > 0 ? -1.25f : -1.1f;
                case GATHER -> Mth.lerp(swing, -1.1f, -1.9f);
                case SCATTER -> Mth.lerp(swing, -1.4f, -1.8f);
                case TRACE -> side > 0 ? Mth.lerp(swing, -1.9f, -1.2f) : -0.2f;
                case HANG -> Mth.lerp(swing, -2.4f, -3.0f);
                case EXHALE -> Mth.lerp(swing, -2.0f, -1.5f);
                case WHIRL -> -1.4f + work.y * 3 * side;
                case CLEAVE -> Mth.lerp(swing, -2.9f, -0.6f);
                case BECKON -> side > 0 ? Mth.lerp(swing, -1.6f, -1.0f) : -0.2f;
                case HOIST -> Mth.lerp(swing, -2.8f, -0.9f);
                case GRATE -> Mth.lerp(swing, -1.2f, -1.5f) + work.z * 2;
                case CRANK -> side > 0 ? -1.1f + work.y * 3 : -0.9f;
                case HOOK -> side > 0 ? Mth.lerp(swing, -0.9f, -2.5f) : -0.2f;
                case BUNDLE -> Mth.lerp(swing, -1.0f, -1.6f) + work.y * 2;
                case TIPTOE -> side > 0 ? -1.2f + work.y * 2 : -0.95f;
                case DRAPE -> Mth.lerp(swing, -2.9f, -0.7f);
                case SLIP -> side > 0 ? Mth.lerp(swing, -0.7f, 0.4f) : Mth.lerp(swing, 0.4f, -0.7f);
                case MUTE -> Mth.lerp(swing, -2.3f, -1.0f);
            };
            float spread = switch (active.gesture) {
                case STOMP, TOLL -> 0.15f;
                case SWEEP, PRESS -> Mth.lerp(swing, -0.4f, 0.9f);
                case THROW -> 0.1f;
                // Лівий лікоть відведено, долоня біля вуха. Наприкінці руки розкриваються в боки.
                case LISTEN -> Mth.lerp(swing, side > 0 ? -0.1f : -0.55f, 1.4f);
                case BREATHE -> side > 0 ? Mth.lerp(swing, -0.7f, 0.2f) : 0.1f;
                case FLICK -> Mth.lerp(swing, -0.6f, 0.8f);
                case BLOW -> -0.55f;
                case FRAME -> Mth.lerp(swing, -0.35f, 0.15f);
                case RIM -> (side > 0 ? Mth.lerp(swing, -0.5f, 0.4f) : -0.45f) + work.x * 2;
                case KNEAD, SPIN -> -0.35f;
                case LOB -> -0.2f;
                case STOKE -> side > 0 ? -0.1f : -0.4f;
                case TWIRL -> side > 0 ? 0.1f + work.x : -0.3f;
                case STRETCH -> Mth.lerp(swing, -0.6f, 1.0f);
                case REEL, HEAVE -> -0.2f;
                case FLING -> side > 0 ? Mth.lerp(swing, 0.5f, -0.2f) : Mth.lerp(swing, -0.9f, -0.2f);
                case CINCH -> Mth.lerp(swing, -0.9f, 0.8f);
                case DEAL -> side > 0 ? Mth.lerp(swing, -0.7f, 0.5f) : -0.5f;
                case STAMP -> side > 0 ? -0.35f : -0.45f;
                case DISPATCH -> -0.25f;
                case SEAL -> Mth.lerp(swing, -0.95f, 0.4f);
                case ROLL -> 0.05f;
                case SWAY -> side > 0 ? Mth.lerp(swing, -0.3f, 0) + work.x * 3 : 0.05f;
                case OIL -> side > 0 ? -0.45f : -0.5f;
                case LAUNCH -> side > 0 ? Mth.lerp(swing, -0.6f, 0.2f) + work.x * 2 : -0.4f;
                case SET -> -0.4f + work.x;
                case POINT -> side > 0 ? -0.05f : 0.1f;
                case PUMP -> Mth.lerp(swing, -0.35f, -0.6f) + work.x * 2;
                case SMEAR -> side > 0 ? Mth.lerp(swing, -0.9f, 0) : -0.6f;
                case GATHER -> -0.5f;
                case SCATTER -> Mth.lerp(swing, -0.7f, 1.2f);
                case TRACE -> side > 0 ? -0.2f + work.x * 3 : 0.1f;
                case HANG -> Mth.lerp(swing, -0.15f, 0.15f);
                case EXHALE -> Mth.lerp(swing, -0.65f, -0.2f);
                case WHIRL -> work.x * 3;
                case CLEAVE -> -0.35f;
                case BECKON -> side > 0 ? -0.15f : 0.1f;
                case HOIST -> 0.35f;
                case GRATE -> -0.55f;
                case CRANK -> side > 0 ? -0.2f + work.x * 2 : -0.5f;
                case HOOK -> side > 0 ? -0.1f : 0.1f;
                case BUNDLE -> -0.55f;
                case TIPTOE -> side > 0 ? -0.55f + work.x * 3 : -0.5f;
                case DRAPE -> Mth.lerp(swing, -0.2f, 0.5f);
                case SLIP -> -0.35f;
                case MUTE -> Mth.lerp(swing, -0.2f, -0.5f);
            };
            var arm = side > 0 ? model.rightArm : model.leftArm;
            arm.xRot = Mth.lerp(weight, arm.xRot, pitch);
            arm.yRot = Mth.lerp(weight, arm.yRot, side * spread);
            arm.zRot = Mth.lerp(weight, arm.zRot, 0);
        }
    }
}
