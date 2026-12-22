package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.construct.BakedShellEntity;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Робота з глиною: налипає на ворога, від жару печі твердіє й нарешті тріскає від удару. */
public final class ClayWork {
    public static final int MAX = 3;
    private static final int WET_TICKS = 160;

    private ClayWork() {}

    /** Скільки шарів сирої глини на істоті. */
    public static int layers(LivingEntity target) {
        MobEffectInstance effect = target.getEffect(ModEffects.CLAYED);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    public static void smear(LivingEntity target, int amount) {
        if (target.hasEffect(ModEffects.BAKED)) {
            return;
        }
        int total = Math.min(MAX, layers(target) + amount);
        target.addEffect(new MobEffectInstance(ModEffects.CLAYED, WET_TICKS, total - 1, false, true, true));
        splash((ServerLevel) target.level(), target.position().add(0, target.getBbHeight() / 2, 0), 8);
    }

    /** Обпалює сиру глину: ворог застигає в череп'яній шкаралупі. Повертає false, якщо обпалювати нічого. */
    public static boolean bake(ServerPlayer owner, LivingEntity target) {
        int layers = layers(target);
        if (layers == 0) {
            return false;
        }
        target.removeEffect(ModEffects.CLAYED);
        target.addEffect(new MobEffectInstance(ModEffects.BAKED, 20 + 15 * layers, layers - 1, false, false, true));
        target.level().addFreshEntity(BakedShellEntity.create(owner, target));
        target.level().playSound(null, target.blockPosition(), ModSounds.CLAY_BAKE.get(), SoundSource.PLAYERS, 1, 1);
        return true;
    }

    /** Розбиває шкаралупу. Повертає додаткову шкоду для удару, який це зробив. */
    static float crack(LivingEntity target) {
        MobEffectInstance shell = target.getEffect(ModEffects.BAKED);
        if (shell == null) {
            return 0;
        }
        target.removeEffect(ModEffects.BAKED);
        ServerLevel level = (ServerLevel) target.level();
        level.sendParticles(ModParticles.POTSHERD.get(), target.getX(), target.getY(0.6), target.getZ(), 30, 0.4, 0.5, 0.4, 0.3);
        level.playSound(null, target.blockPosition(), ModSounds.CLAY_CRACK.get(), SoundSource.PLAYERS, 1.2f, 1);
        return 3 + 2.5f * (shell.getAmplifier() + 1);
    }

    /** Мокра глина розлітається навсібіч і налипає на ворогів. */
    public static void splatter(ServerPlayer owner, ServerLevel level, Vec3 center, float radius) {
        Targets.enemiesAround(owner, center, radius, 2.5).forEach(target -> smear(target, 1));
        splash(level, center, 30);
        level.playSound(null, center.x, center.y, center.z, ModSounds.CLAY_SPLAT.get(), SoundSource.PLAYERS, 1, 0.8f);
    }

    static void splash(ServerLevel level, Vec3 center, int count) {
        level.sendParticles(ModParticles.CLAY.get(), center.x, center.y, center.z, count, 0.35, 0.3, 0.35, 0.12);
    }
}
