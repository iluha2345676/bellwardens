package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Скалки: застрягають у ворогові й чекають, доки келих змусить їх задзвеніти. */
public final class Shards {
    public static final int MAX = 5;
    private static final int LIFETIME = 200;

    private Shards() {}

    public static int count(LivingEntity target) {
        MobEffectInstance effect = target.getEffect(ModEffects.SHARDS);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    public static void add(LivingEntity target, int amount) {
        int total = Math.min(MAX, count(target) + amount);
        target.addEffect(new MobEffectInstance(ModEffects.SHARDS, LIFETIME, total - 1, false, true, true));
    }

    /** Скляна річ розбивається: ранить усіх довкола й лишає в них скалки. */
    public static void burst(ServerPlayer owner, Entity source, Vec3 center, float radius, float damage) {
        ServerLevel level = (ServerLevel) source.level();
        for (LivingEntity target : Targets.enemiesAround(owner, center, radius, 3)) {
            target.invulnerableTime = 0;
            Targets.hurt(owner, source, target, damage);
            add(target, 1);
        }
        level.sendParticles(ModParticles.SHARD.get(), center.x, center.y, center.z, 40, 0.5, 0.6, 0.5, 0.35);
        level.playSound(null, center.x, center.y, center.z, ModSounds.GLASS_SHATTER.get(), SoundSource.PLAYERS, 1,
                0.9f + level.random.nextFloat() * 0.2f);
    }
}
