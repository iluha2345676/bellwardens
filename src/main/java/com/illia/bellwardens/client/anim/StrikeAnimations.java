package com.illia.bellwardens.client.anim;

import com.illia.bellwardens.client.ClientAuras;
import com.illia.bellwardens.client.combat.CameraShake;
import com.illia.bellwardens.client.combat.EchoTrail;
import com.illia.bellwardens.client.shader.ScreenEffects;
import com.illia.bellwardens.combat.Strike;
import com.illia.bellwardens.network.StrikePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Бойові рухи зі зброєю в руці: кожен удар комбо, такт, парирування та стійка блоку мають свою позу. */
public final class StrikeAnimations {
    private record Active(Strike strike, long startedAt) {
        float progress(long gameTime, float partialTick) {
            return (gameTime - startedAt + partialTick) / strike.duration;
        }
    }

    /** Зсув і поворот руки з предметом перед камерою. Кути у градусах. */
    private record Offset(float x, float y, float z, float pitch, float yaw, float roll) {
        static final Offset NONE = new Offset(0, 0, 0, 0, 0, 0);
        static final Offset GUARD = new Offset(-0.32f, 0.16f, -0.1f, 0, 20, 58);

        Offset times(float k) {
            return new Offset(x * k, y * k, z * k, pitch * k, yaw * k, roll * k);
        }

        Offset plus(Offset o) {
            return new Offset(x + o.x, y + o.y, z + o.z, pitch + o.pitch, yaw + o.yaw, roll + o.roll);
        }
    }

    private static final Map<Integer, Active> ACTIVE = new HashMap<>();
    /** Наскільки піднято блок власного гравця: зараз і тік тому. */
    private static float guard;
    private static float guardBefore;
    private static Matrix4f savedPose;
    private static Matrix3f savedNormal;

    private StrikeAnimations() {}

    public static void start(StrikePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        ACTIVE.put(payload.entityId(), new Active(payload.strike(), minecraft.level.getGameTime()));
        if (payload.strike() == Strike.DODGE) {
            EchoTrail.start(payload.entityId());
        }
        if (minecraft.player != null && payload.entityId() == minecraft.player.getId()) {
            stopSwing(minecraft.player);
            ScreenEffects.onStrike(payload.strike());
            CameraShake.add(switch (payload.strike()) {
                case HAMMER -> 0.9f;
                case BEAT, PARRY -> 0.6f;
                case PUSH, ROUND -> 0.5f;
                default -> 0;
            });
        }
    }

    public static void tick(Minecraft minecraft) {
        long now = minecraft.level.getGameTime();
        ACTIVE.values().removeIf(active -> active.progress(now, 0) >= 1 || active.startedAt > now);
        Active own = ACTIVE.get(minecraft.player.getId());
        if (own != null && own.strike != Strike.DODGE) {
            stopSwing(minecraft.player);
        }
        guardBefore = guard;
        guard = Mth.approach(guard, ClientAuras.isGuarding(minecraft.player.getId()) ? 1 : 0, 0.34f);
    }

    /** Звичайний помах гри накладався б на власну позу й ховав зброю за краєм екрана. */
    private static void stopSwing(LocalPlayer player) {
        player.swinging = false;
        player.swingTime = 0;
        player.attackAnim = 0;
        player.oAttackAnim = 0;
    }

    public static void clear() {
        ACTIVE.clear();
        guard = 0;
        guardBefore = 0;
    }

    // --- Від першої особи ---

    public static void renderFirstPerson(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        PoseStack poseStack = event.getPoseStack();
        if (event.getHand() == InteractionHand.OFF_HAND) {
            // Обидві руки малюються з того самого стану, тому рух головної руки треба прибрати.
            if (savedPose != null) {
                poseStack.last().pose().set(savedPose);
                poseStack.last().normal().set(savedNormal);
                savedPose = null;
            }
            return;
        }
        savedPose = null;
        float partialTick = event.getPartialTick();
        Offset offset = Offset.GUARD.times(Mth.lerp(partialTick, guardBefore, guard));
        Active active = ACTIVE.get(minecraft.player.getId());
        if (active != null) {
            offset = offset.plus(offset(active.strike, Mth.clamp(active.progress(minecraft.level.getGameTime(), partialTick), 0, 1)));
        }
        if (offset.equals(Offset.NONE) || offset.equals(Offset.GUARD.times(0))) {
            return;
        }
        savedPose = new Matrix4f(poseStack.last().pose());
        savedNormal = new Matrix3f(poseStack.last().normal());
        int side = minecraft.player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        float px = side * 0.56f;
        poseStack.translate(px + side * offset.x, -0.52f + offset.y, -0.72f + offset.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * offset.yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(offset.pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * offset.roll));
        poseStack.translate(-px, 0.52f, 0.72f);
    }

    private static Offset offset(Strike strike, float t) {
        float hit = blow(t);
        float hold = Mth.sin(t * Mth.PI);
        float slash = ease(Math.min(1, t / 0.55f));
        float cover = Math.min(1, hold * 2.2f);
        return switch (strike) {
            case LEFT -> new Offset(Mth.lerp(slash, 0.2f, -0.95f), 0.2f, -0.2f, -15 * slash, Mth.lerp(slash, -15, 45), Mth.lerp(slash, -5, 70)).times(cover);
            case RIGHT -> new Offset(Mth.lerp(slash, -0.95f, 0.1f), 0.25f, -0.2f, -15 * slash, Mth.lerp(slash, 45, -30), Mth.lerp(slash, 65, -60)).times(cover);
            case THRUST -> new Offset(-0.42f, 0.28f, -0.55f, -62, 8, 0).times(hit);
            case PUSH -> new Offset(-0.4f, 0.4f, -0.6f, -10, 60, 20).times(hit);
            // Зброя проходить коло зліва направо через увесь екран.
            case ROUND -> new Offset(Mth.lerp(ease(t), -1.3f, 0.4f), 0.3f, -0.35f, 0, Mth.lerp(ease(t), 95, -60), -70).times(cover);
            case HAMMER -> t < 0.45f ? new Offset(-0.35f, 0.5f, 0.15f, 65, 0, 0).times(ease(t / 0.45f))
                    : new Offset(-0.4f, Mth.lerp(blow((t - 0.45f) / 0.55f), 0.4f, -0.1f), -0.3f, Mth.lerp(ease(Math.min(1, (t - 0.45f) * 6)), 65, -75), 0, 0)
                            .times(1 - ease(Mth.clamp((t - 0.7f) / 0.3f, 0, 1)));
            // Рука дрібно тремтить, наче тримає щойно вдарений дзвін.
            case BEAT -> new Offset(-0.15f, 0.05f, -0.3f, 0, 0, 14 * Mth.sin(t * 38)).times((1 - t) * (1 - t));
            case PARRY -> new Offset(-0.1f, 0.2f, -0.35f, 0, -25, 30).times(hit);
            case DODGE -> new Offset(0.1f, -0.2f, 0.1f, 0, 0, -20).times(hold);
        };
    }

    /** Короткий замах назад, різкий удар і повільне повернення. */
    private static float blow(float t) {
        if (t < 0.15f) {
            return -0.25f * ease(t / 0.15f);
        }
        return t < 0.4f ? Mth.lerp(ease((t - 0.15f) / 0.25f), -0.25f, 1) : 1 - ease((t - 0.4f) / 0.6f);
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    // --- Від третьої особи ---

    /** Викликається з HumanoidModelMixin після жестів. */
    public static void poseModel(LivingEntity entity, HumanoidModel<?> model) {
        int side = entity.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        var main = side > 0 ? model.rightArm : model.leftArm;
        var off = side > 0 ? model.leftArm : model.rightArm;
        if (ClientAuras.isGuarding(entity.getId())) {
            turn(main, 1, -1.25f, side * -0.65f, side * 0.35f);
            turn(off, 1, -1.0f, side * 0.55f, 0);
        }
        Active active = ACTIVE.isEmpty() ? null : ACTIVE.get(entity.getId());
        if (active == null) {
            return;
        }
        float t = Mth.clamp(active.progress(entity.level().getGameTime(),
                Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)), 0, 1);
        float weight = Math.min(1, Mth.sin(t * Mth.PI) * 2.5f);
        float swing = ease(Mth.clamp((t - 0.1f) / 0.4f, 0, 1));
        // Нахил уперед (від'ємний піднімає руку) та поворот плеча: додатний назовні, від'ємний до середини.
        switch (active.strike) {
            case LEFT -> turn(main, weight, -1.5f, side * Mth.lerp(swing, 0.9f, -1.0f), 0);
            case RIGHT -> turn(main, weight, -1.4f, side * Mth.lerp(swing, -1.0f, 1.0f), 0);
            case THRUST -> turn(main, weight, Mth.lerp(swing, -0.4f, -1.6f), 0, 0);
            case PUSH -> {
                turn(main, weight, Mth.lerp(swing, -0.6f, -1.6f), side * -0.25f, 0);
                turn(off, weight, Mth.lerp(swing, -0.6f, -1.6f), side * 0.25f, 0);
            }
            case ROUND -> {
                turn(main, weight, -1.5f, side * Mth.lerp(ease(t), -1.7f, 1.7f), 0);
                turn(off, weight, 0.6f, side * -0.4f, 0);
            }
            case HAMMER -> {
                float fall = ease(Mth.clamp((t - 0.4f) / 0.2f, 0, 1));
                turn(main, weight, Mth.lerp(fall, -3.0f, -0.5f), side * -0.2f, 0);
                turn(off, weight, Mth.lerp(fall, -3.0f, -0.5f), side * 0.2f, 0);
            }
            case BEAT -> turn(main, weight, -1.3f + 0.12f * Mth.sin(t * 38), side * -0.2f, 0);
            case PARRY -> turn(main, weight, -1.6f, side * Mth.lerp(swing, -0.9f, 0.5f), 0);
            case DODGE -> {
                turn(main, weight, 0.9f, 0, 0);
                turn(off, weight, 0.9f, 0, 0);
            }
        }
    }

    private static void turn(ModelPart arm, float weight, float pitch, float yaw, float roll) {
        arm.xRot = Mth.lerp(weight, arm.xRot, pitch);
        arm.yRot = Mth.lerp(weight, arm.yRot, yaw);
        arm.zRot = Mth.lerp(weight, arm.zRot, roll);
    }
}
