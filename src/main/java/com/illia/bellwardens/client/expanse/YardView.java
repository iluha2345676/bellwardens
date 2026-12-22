package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.render.Meshes;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.rust.YardRhythm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** «Цвинтар машин»: табло засвічує наступну машину, підлога показує, де вона пройде, а тоді падають преси, мчить вантаж крана або вмикається подрібнювач. */
final class YardView implements ExpanseView {
    static final YardView INSTANCE = new YardView();
    private static final RenderType LIGHT = RenderType.lightning();
    private static final RenderType METAL = RenderType.entityCutoutNoCull(Meshes.IRON);
    private static final RenderType RUSTY = RenderType.entityCutoutNoCull(Meshes.RUSTED);
    private static final int ALERT = 0xFF7A2A;
    private static final float EDGE = ExpanseDimension.RADIUS - 1;
    /** Стільки тіків після удару машина ще видна. */
    private static final float WORK_TICKS = 26;
    private static final float PRESS_HEIGHT = 11;

    private YardView() {}

    @Override
    public int kind() {
        return 8;
    }

    @Override
    public float mood(float age) {
        return YardRhythm.warning(age);
    }

    @Override
    public Fog fog(float mood) {
        return new Fog(Mth.lerp(mood, 0.33f, 0.40f), Mth.lerp(mood, 0.215f, 0.20f), Mth.lerp(mood, 0.12f, 0.09f), 24, 70);
    }

    @Override
    public Hint hint(float age, boolean own) {
        if (age % YardRhythm.PERIOD < YardRhythm.WARN) {
            return null;
        }
        if (own) {
            return Hint.of("yard_own", 0xFFC890);
        }
        return Hint.of(switch (YardRhythm.machine((int) age / YardRhythm.PERIOD)) {
            case PRESS -> "yard_press";
            case CRANE -> "yard_crane";
            case SHREDDER -> "yard_shredder";
        }, 0xFFC890);
    }

    @Override
    public SoundEvent ambience() {
        return ModSounds.YARD_AMBIENT.get();
    }

    @Override
    public void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age) {
        if (random.nextInt(5) == 0) {
            level.addParticle(ModParticles.RUST.get(), spot.x, spot.y + 5, spot.z, 0.02, 0, 0.01);
        }
    }

    @Override
    public void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y + 1.03 - camera.y, center.z - camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        int next = (int) age / YardRhythm.PERIOD;
        float phase = age % YardRhythm.PERIOD;
        float warning = YardRhythm.warning(age);
        // Машина, що попереджає, вже готується, а та, що щойно вдарила, ще завершує рух.
        boolean working = next > 0 && phase < WORK_TICKS;
        int beat = working ? next - 1 : next;
        float power = working ? 1 : warning;
        if (working || warning > 0) {
            switch (YardRhythm.machine(beat)) {
                case PRESS -> presses(buffers, poseStack.last(), beat, warning, working ? phase : -1, camera.subtract(center));
                case CRANE -> load(buffers, poseStack, power, working ? phase : -1, age);
                case SHREDDER -> shredder(buffers, poseStack, YardRhythm.direction(beat), power, age);
            }
        }
        VertexConsumer light = buffers.getBuffer(LIGHT);
        if (warning > 0) {
            float pulse = (0.35f + 0.3f * warning) * (0.8f + 0.2f * Mth.sin(age * 0.6f));
            mark(light, poseStack.last(), next, pulse, age);
        }
        board(light, poseStack.last(), next, warning, age);
        buffers.endBatch(LIGHT);
        poseStack.popPose();
    }

    /** Плити висять під стелею, поволі опускаються, б'ють і повертаються вгору. */
    private static void presses(MultiBufferSource.BufferSource buffers, PoseStack.Pose pose, int beat, float warning, float struck, Vec3 eye) {
        float y = struck < 0 ? PRESS_HEIGHT - 4 * warning + (warning > 0.95f ? (0.95f - warning) * 130 : 0)
                : struck < 8 ? 0.05f : Mth.lerp(Math.min(1, (struck - 8) / 16), 0.05f, PRESS_HEIGHT);
        VertexConsumer rusty = buffers.getBuffer(RUSTY);
        for (int column = -3; column <= 3; column++) {
            for (int row = -3; row <= 3; row++) {
                float x = column * YardRhythm.PLATE;
                float z = row * YardRhythm.PLATE;
                if (YardRhythm.isPressed(beat, column, row) && x * x + z * z < EDGE * EDGE) {
                    float half = YardRhythm.PLATE / 2f - 0.3f;
                    // Плита над самою камерою спиняється над головою, щоб не закрити весь екран.
                    boolean overhead = Math.abs(eye.x - x) < half + 0.3f && Math.abs(eye.z - z) < half + 0.3f;
                    float bottom = Math.max(overhead ? (float) eye.y + 0.6f : 0.05f, y);
                    Meshes.box(rusty, pose, x - half, bottom, z - half, x + half, bottom + 1, z + half, -1, LightTexture.FULL_BRIGHT);
                    Meshes.box(rusty, pose, x - 0.7f, bottom + 1, z - 0.7f, x + 0.7f, 26, z + 0.7f, 0xFFB0A89C, LightTexture.FULL_BRIGHT);
                }
            }
        }
        buffers.endBatch(RUSTY);
    }

    /** Важка куля на ланцюгу: спершу розхитується, а в мить удару облітає коло. */
    private static void load(MultiBufferSource.BufferSource buffers, PoseStack poseStack, float power, float struck, float age) {
        float middle = (float) (YardRhythm.RING_INNER + YardRhythm.RING_OUTER) / 2;
        float turn = struck < 0 ? 0.25f * Mth.sin(age * 0.25f) * power : Mth.TWO_PI * Math.min(1, struck / 14);
        float x = Mth.cos(turn) * middle;
        float z = Mth.sin(turn) * middle;
        float y = struck < 0 ? 9 - 5 * power : struck < 14 ? 1 : 1 + (struck - 14) * 0.7f;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotation(-turn));
        VertexConsumer rusty = buffers.getBuffer(RUSTY);
        PoseStack.Pose pose = poseStack.last();
        // Вантаж: пресований куб брухту в сталевих обіймах.
        Meshes.box(rusty, pose, -3.6f, 0, -1.6f, 3.6f, 3, 1.6f, -1, LightTexture.FULL_BRIGHT);
        Meshes.box(rusty, pose, -3.8f, 1.2f, -1.8f, 3.8f, 1.8f, 1.8f, 0xFF8A8078, LightTexture.FULL_BRIGHT);
        for (float link = 3; link < 24; link += 0.9f) {
            boolean flat = Math.round(link / 0.9f) % 2 == 0;
            Meshes.box(rusty, pose, flat ? -0.3f : -0.1f, link, flat ? -0.1f : -0.3f, flat ? 0.3f : 0.1f, link + 1, flat ? 0.1f : 0.3f, 0xFFB0A89C, LightTexture.FULL_BRIGHT);
        }
        buffers.endBatch(RUSTY);
        poseStack.popPose();
    }

    /** Ряд зубчастих валів уздовж безпечної лінії: вони їдуть від неї до краю двору. */
    private static void shredder(MultiBufferSource.BufferSource buffers, PoseStack poseStack, int direction, float power, float age) {
        VertexConsumer metal = buffers.getBuffer(METAL);
        for (int shaft = 0; shaft < 5; shaft++) {
            float x = direction * ((float) YardRhythm.SHREDDER + 2.5f + shaft * 4.4f);
            float reach = Mth.sqrt(Math.max(0, EDGE * EDGE - x * x)) - 1;
            poseStack.pushPose();
            poseStack.translate(x, Mth.lerp(power, -1.2f, 0.25f), 0);
            poseStack.mulPose(Axis.ZP.rotation(-direction * age * 0.25f * power));
            for (int blade = 0; blade < 3; blade++) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(60));
                for (float z = -reach + (blade * 1.1f); z < reach; z += 3.3f) {
                    Meshes.box(metal, poseStack.last(), -0.95f, -0.16f, z, 0.95f, 0.16f, z + 1.3f, 0xFFC0A890, LightTexture.FULL_BRIGHT);
                }
            }
            poseStack.popPose();
        }
        buffers.endBatch(METAL);
    }

    /** Помаранчеві смуги на підлозі там, де пройде машина. */
    private static void mark(VertexConsumer buffer, PoseStack.Pose pose, int beat, float alpha, float age) {
        switch (YardRhythm.machine(beat)) {
            case PRESS -> {
                for (int column = -3; column <= 3; column++) {
                    for (int row = -3; row <= 3; row++) {
                        if (YardRhythm.isPressed(beat, column, row)) {
                            square(buffer, pose, column * YardRhythm.PLATE, row * YardRhythm.PLATE, alpha);
                        }
                    }
                }
            }
            case CRANE -> {
                for (int i = 0; i < 64; i++) {
                    // Світлі пасма біжать у той бік, куди полетить вантаж.
                    float own = alpha * (0.65f + 0.35f * Mth.sin(i * 0.6f - age * 0.4f));
                    float a = Mth.TWO_PI * i / 64;
                    float b = Mth.TWO_PI * (i + 1) / 64;
                    float inner = (float) YardRhythm.RING_INNER;
                    float outer = (float) YardRhythm.RING_OUTER;
                    Meshes.glow(buffer, pose, Mth.cos(a) * inner, 0, Mth.sin(a) * inner, ALERT, own);
                    Meshes.glow(buffer, pose, Mth.cos(b) * inner, 0, Mth.sin(b) * inner, ALERT, own);
                    Meshes.glow(buffer, pose, Mth.cos(b) * outer, 0, Mth.sin(b) * outer, ALERT, own);
                    Meshes.glow(buffer, pose, Mth.cos(a) * outer, 0, Mth.sin(a) * outer, ALERT, own);
                }
            }
            case SHREDDER -> {
                int direction = YardRhythm.direction(beat);
                for (float at = (float) YardRhythm.SHREDDER; at < EDGE - 1; at++) {
                    float own = alpha * (Mth.positiveModulo(at - age * 0.3f, 5) < 2.5f ? 1 : 0.45f);
                    // Вершини йдуть зліва направо в обох напрямках, інакше смугу видно лише знизу.
                    float left = Math.min(direction * at, direction * (at + 1));
                    float leftReach = Mth.sqrt(EDGE * EDGE - left * left);
                    float rightReach = Mth.sqrt(EDGE * EDGE - (left + 1) * (left + 1));
                    Meshes.glow(buffer, pose, left, 0, -leftReach, ALERT, own);
                    Meshes.glow(buffer, pose, left, 0, leftReach, ALERT, own);
                    Meshes.glow(buffer, pose, left + 1, 0, rightReach, ALERT, own);
                    Meshes.glow(buffer, pose, left + 1, 0, -rightReach, ALERT, own);
                }
            }
        }
    }

    /** Квадрат плити, обрізаний краєм двору. */
    private static void square(VertexConsumer buffer, PoseStack.Pose pose, float x, float z, float alpha) {
        float half = YardRhythm.PLATE / 2f - 0.2f;
        for (int i = 0; i < YardRhythm.PLATE; i++) {
            float from = x - half + i * half * 2 / YardRhythm.PLATE;
            float to = from + half * 2 / YardRhythm.PLATE;
            float limit = Mth.sqrt(Math.max(0, EDGE * EDGE - Math.max(from * from, to * to)));
            float low = Math.max(z - half, -limit);
            float high = Math.min(z + half, limit);
            if (low < high) {
                Meshes.glow(buffer, pose, from, 0, low, ALERT, alpha);
                Meshes.glow(buffer, pose, from, 0, high, ALERT, alpha);
                Meshes.glow(buffer, pose, to, 0, high, ALERT, alpha);
                Meshes.glow(buffer, pose, to, 0, low, ALERT, alpha);
            }
        }
    }

    /** Табло на північній стіні: три знаки машин. Наступна блимає. */
    private static void board(VertexConsumer buffer, PoseStack.Pose pose, int beat, float warning, float age) {
        for (YardRhythm.Machine machine : YardRhythm.Machine.values()) {
            float x = -5.5f + machine.ordinal() * 5.5f;
            boolean next = YardRhythm.machine(beat) == machine;
            float alpha = next ? warning > 0 ? 0.7f + 0.3f * Mth.sin(age * 0.8f) : 0.6f : 0.14f;
            for (int cell = 0; cell < 25; cell++) {
                int column = cell % 5;
                int row = cell / 5;
                boolean on = switch (machine) {
                    case PRESS -> (column + row) % 2 == 0;
                    case CRANE -> column % 4 == 0 && row > 0 && row < 4 || row % 4 == 0 && column > 0 && column < 4;
                    case SHREDDER -> Math.abs(row - 2) == (YardRhythm.direction(beat) > 0 ? 4 - column : column) - 1 || row == 2;
                };
                if (on) {
                    float left = x - 2 + column * 0.8f;
                    float bottom = 7.4f + row * 0.8f;
                    Meshes.glow(buffer, pose, left, bottom, -29.4f, ALERT, alpha);
                    Meshes.glow(buffer, pose, left + 0.7f, bottom, -29.4f, ALERT, alpha);
                    Meshes.glow(buffer, pose, left + 0.7f, bottom + 0.7f, -29.4f, ALERT, alpha);
                    Meshes.glow(buffer, pose, left, bottom + 0.7f, -29.4f, ALERT, alpha);
                }
            }
        }
    }
}
