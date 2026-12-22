package com.illia.bellwardens.client.particle;

import com.illia.bellwardens.particle.RingOptions;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Коло звуку: лежить на землі й розходиться до заданого радіуса. */
public final class RingParticle extends TextureSheetParticle {
    private final float radius;

    private RingParticle(ClientLevel level, double x, double y, double z, RingOptions options, SpriteSet sprites) {
        super(level, x, y, z);
        radius = options.radius();
        rCol = (options.color() >> 16 & 255) / 255f;
        gCol = (options.color() >> 8 & 255) / 255f;
        bCol = (options.color() & 255) / 255f;
        lifetime = 10 + Mth.ceil(radius);
        hasPhysics = false;
        pickSprite(sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        float progress = Mth.clamp((age + partialTick) / lifetime, 0, 1);
        float size = radius * Mth.sin(progress * Mth.HALF_PI);
        alpha = 1 - progress * progress;
        Vec3 eye = camera.getPosition();
        float cx = (float) (x - eye.x);
        float cy = (float) (y - eye.y);
        float cz = (float) (z - eye.z);
        // Двічі, з протилежним обходом: коло видно і згори, і знизу.
        corner(buffer, cx - size, cy, cz - size, getU0(), getV0());
        corner(buffer, cx - size, cy, cz + size, getU0(), getV1());
        corner(buffer, cx + size, cy, cz + size, getU1(), getV1());
        corner(buffer, cx + size, cy, cz - size, getU1(), getV0());
        corner(buffer, cx + size, cy, cz - size, getU1(), getV0());
        corner(buffer, cx + size, cy, cz + size, getU1(), getV1());
        corner(buffer, cx - size, cy, cz + size, getU0(), getV1());
        corner(buffer, cx - size, cy, cz - size, getU0(), getV0());
    }

    private void corner(VertexConsumer buffer, float px, float py, float pz, float u, float v) {
        buffer.addVertex(px, py, pz).setUv(u, v).setColor(rCol, gCol, bCol, alpha).setLight(LightTexture.FULL_BRIGHT);
    }

    @Override
    public AABB getRenderBoundingBox(float partialTick) {
        return getBoundingBox().inflate(radius);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Створює кола. */
    public record Provider(SpriteSet sprites) implements ParticleProvider<RingOptions> {
        @Override
        public Particle createParticle(RingOptions options, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new RingParticle(level, x, y, z, options, sprites);
        }
    }
}
