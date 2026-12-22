package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.particle.RingOptions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр частинок. */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Bellwardens.MOD_ID);

    /** Краплі світла, що спливають угору. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DROPLET =
            PARTICLES.register("droplet", () -> new SimpleParticleType(false));
    /** Клапті піни, що падають. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FOAM =
            PARTICLES.register("foam", () -> new SimpleParticleType(false));
    /** Коло звуку, що розходиться по землі. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<RingOptions>> RING =
            PARTICLES.register("ring", () -> new ParticleType<>(true) {
                @Override
                public MapCodec<RingOptions> codec() {
                    return RingOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, RingOptions> streamCodec() {
                    return RingOptions.STREAM_CODEC;
                }
            });

    /** Мідні насічки, що вилітають із цілі від удару в такт. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NOTCH =
            PARTICLES.register("notch", () -> new SimpleParticleType(false));

    /** Скалка скла. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHARD =
            PARTICLES.register("shard", () -> new SimpleParticleType(false));
    /** Клапоть сирої глини. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CLAY =
            PARTICLES.register("clay", () -> new SimpleParticleType(false));
    /** Черепок випаленої глини. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> POTSHERD =
            PARTICLES.register("potsherd", () -> new SimpleParticleType(false));
    /** Жарина з печі, що злітає вгору. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER =
            PARTICLES.register("ember", () -> new SimpleParticleType(false));

    /** Обривок нитки. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> THREAD =
            PARTICLES.register("thread", () -> new SimpleParticleType(false));
    /** Клаптик листа, що повільно падає. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PAPER =
            PARTICLES.register("paper", () -> new SimpleParticleType(false));

    /** Дрібне коліщатко чи пружинка. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> COG =
            PARTICLES.register("cog", () -> new SimpleParticleType(false));
    /** Крапля воску. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WAX =
            PARTICLES.register("wax", () -> new SimpleParticleType(false));
    /** Порошина світла, що кружляє з бджолами. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> POLLEN =
            PARTICLES.register("pollen", () -> new SimpleParticleType(false));

    /** Шестикутна сніжинка. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAKE =
            PARTICLES.register("flake", () -> new SimpleParticleType(false));
    /** Лусочка іржі. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RUST =
            PARTICLES.register("rust", () -> new SimpleParticleType(false));

    /** Пушинка вати. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LINT =
            PARTICLES.register("lint", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
