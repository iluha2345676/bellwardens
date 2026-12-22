package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Кручена мотузка між двома точками: тригранна, з провисанням і дрижанням. */
public final class RopeMesh {
    public static final RenderType TYPE = RenderType.entityCutoutNoCull(Bellwardens.id("textures/entity/rope.png"));
    private static final int SIDES = 3;
    private static final double PIECE = 0.5;
    private static final int MAX_PIECES = 48;

    private RopeMesh() {}

    /** Місце біля правої руки, звідки виходить мотузка. Для власної камери нижче, щоб не закривати огляд. */
    static Vec3 hand(Entity holder, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean own = holder == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
        float yaw = holder.getViewYRot(partialTick);
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        return holder.getPosition(partialTick).add(0, holder.getBbHeight() * (own ? 0.62 : 0.7), 0)
                .add(right.scale(0.35)).add(forward.scale(own ? 0.55 : 0.4));
    }

    /** Точки рахуються відносно poseStack. sag це провисання посередині в блоках. */
    static void draw(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, double sag, float thickness, int light) {
        Vec3 line = to.subtract(from);
        double length = line.length();
        if (length < 0.02) {
            return;
        }
        int pieces = Mth.clamp((int) Math.ceil(length / PIECE), 1, MAX_PIECES);
        Vec3 way = line.scale(1 / length);
        Vec3 side = (Math.abs(way.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).cross(way).normalize();
        Vec3 up = way.cross(side);
        float tile = (float) (length / pieces) * 1.6f;
        for (int i = 0; i < pieces; i++) {
            Vec3 a = from.add(line.scale((double) i / pieces)).add(0, -sag * Math.sin(Math.PI * i / pieces), 0);
            Vec3 b = from.add(line.scale((double) (i + 1) / pieces)).add(0, -sag * Math.sin(Math.PI * (i + 1) / pieces), 0);
            for (int k = 0; k < SIDES; k++) {
                Vec3 first = around(side, up, k, thickness);
                Vec3 second = around(side, up, k + 1, thickness);
                Vec3 normal = first.add(second).normalize();
                corner(buffer, pose, a.add(first), 0, i * tile, normal, light);
                corner(buffer, pose, a.add(second), 1, i * tile, normal, light);
                corner(buffer, pose, b.add(second), 1, (i + 1) * tile, normal, light);
                corner(buffer, pose, b.add(first), 0, (i + 1) * tile, normal, light);
            }
        }
    }

    private static Vec3 around(Vec3 side, Vec3 up, int corner, float thickness) {
        double angle = Math.PI * 2 * corner / SIDES;
        return side.scale(Math.cos(angle) * thickness).add(up.scale(Math.sin(angle) * thickness));
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, float u, float v, Vec3 normal, int light) {
        Meshes.lit(buffer, pose, (float) at.x, (float) at.y, (float) at.z, u, v,
                (float) normal.x, (float) normal.y, (float) normal.z, -1, light);
    }

    /** Замкнена петля в площині XZ. */
    static void loop(VertexConsumer buffer, PoseStack.Pose pose, float radius, float y, float thickness, int light) {
        int parts = 12;
        for (int i = 0; i < parts; i++) {
            float a = Mth.TWO_PI * i / parts;
            float b = Mth.TWO_PI * (i + 1) / parts;
            draw(buffer, pose, new Vec3(Mth.cos(a) * radius, y, Mth.sin(a) * radius),
                    new Vec3(Mth.cos(b) * radius, y, Mth.sin(b) * radius), 0, thickness, light);
        }
    }
}
