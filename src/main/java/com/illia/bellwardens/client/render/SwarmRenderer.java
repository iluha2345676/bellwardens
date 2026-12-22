package com.illia.bellwardens.client.render;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.projectile.SwarmEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Рій довкола пасічника: кожна бджола має власне коло, висоту й швидкість. */
final class SwarmRenderer extends EntityRenderer<SwarmEntity> {
    private static final ResourceLocation TEXTURE = Bellwardens.id("textures/entity/bee.png");

    private static void draw(VertexConsumer body, VertexConsumer wings, PoseStack poseStack, int index, float time, boolean ownEyes) {
        float turn = time * (0.07f + 0.013f * index) * (index % 2 == 0 ? 1 : -1) + index * 2.1f;
        // Від першої особи рій тримається далі, нижче й дрібніший, щоб не затуляти приціл.
        float radius = (1.15f + 0.3f * Mth.sin(time * 0.05f + index * 1.7f)) * (ownEyes ? 1.7f : 1);
        float scale = ownEyes ? 0.55f : 0.9f;
        float x = Mth.cos(turn) * radius;
        float z = Mth.sin(turn) * radius;
        float y = (ownEyes ? 0.12f * index - 0.8f : 0.25f * index - 0.55f) + 0.18f * Mth.sin(time * 0.13f + index);
        // Ніс дивиться вздовж кола.
        float yaw = (float) Math.toDegrees(turn) + (index % 2 == 0 ? 0 : 180);
        if (body != null) {
            BeeMesh.body(body, poseStack, x, y, z, yaw, scale);
        } else {
            BeeMesh.wings(wings, poseStack, x, y, z, yaw, scale, time + index);
        }
    }

    SwarmRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SwarmEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        Player keeper = entity.keeper();
        if (keeper != null) {
            Minecraft game = Minecraft.getInstance();
            boolean ownEyes = game.getCameraEntity() == keeper && game.options.getCameraType().isFirstPerson();
            Vec3 shift = keeper.getPosition(partialTick).subtract(entity.getPosition(partialTick)).add(0, 1.1, 0);
            poseStack.translate(shift.x, shift.y, shift.z);
            VertexConsumer body = buffers.getBuffer(BeeMesh.BODY);
            for (int i = 0; i < entity.bees(); i++) {
                draw(body, null, poseStack, i, time, ownEyes);
            }
            VertexConsumer wings = buffers.getBuffer(BeeMesh.WINGS);
            for (int i = 0; i < entity.bees(); i++) {
                draw(null, wings, poseStack, i, time, ownEyes);
            }
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SwarmEntity entity) {
        return TEXTURE;
    }
}
