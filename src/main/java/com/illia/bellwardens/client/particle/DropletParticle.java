package com.illia.bellwardens.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

/** Крапля або клапоть піни. Від'ємна вага змушує її спливати. */
public final class DropletParticle extends TextureSheetParticle {
    private DropletParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                            SpriteSet sprites, float weight, int lifetime) {
        super(level, x, y, z);
        xd = dx;
        yd = dy;
        zd = dz;
        gravity = weight;
        friction = 0.94f;
        quadSize = 0.06f + random.nextFloat() * 0.07f;
        this.lifetime = lifetime + random.nextInt(lifetime / 2 + 1);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        alpha = 1 - (float) age / lifetime;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Створює частинки одного виду з різною вагою й тривалістю. */
    public record Provider(SpriteSet sprites, float weight, int lifetime) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new DropletParticle(level, x, y, z, dx, dy, dz, sprites, weight, lifetime);
        }
    }
}
