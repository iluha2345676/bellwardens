package com.illia.bellwardens.particle;

import com.illia.bellwardens.registry.ModParticles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Параметри кола звуку: колір RGB і кінцевий радіус. */
public record RingOptions(int color, float radius) implements ParticleOptions {
    public static final int AMBER = 0xF0B04E;
    public static final int PATINA = 0x6FD0B0;

    public static final MapCodec<RingOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("color").forGetter(RingOptions::color),
            Codec.floatRange(0.1f, 64).fieldOf("radius").forGetter(RingOptions::radius)
    ).apply(i, RingOptions::new));
    public static final StreamCodec<ByteBuf, RingOptions> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, RingOptions::color,
            ByteBufCodecs.FLOAT, RingOptions::radius,
            RingOptions::new);

    @Override
    public ParticleType<RingOptions> getType() {
        return ModParticles.RING.get();
    }

    /** Показує коло всім, хто поруч. */
    public static void send(ServerLevel level, Vec3 center, int color, float radius) {
        level.sendParticles(new RingOptions(color, radius), center.x, center.y + 0.08, center.z, 1, 0, 0, 0, 0);
    }
}
