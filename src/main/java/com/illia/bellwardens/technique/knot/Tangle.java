package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Петлі на ворогові: кожна сповільнює, а Вузол стягує всіх заплутаних докупи. */
public final class Tangle {
    public static final int MAX = 3;
    private static final int LIFETIME = 160;

    private Tangle() {}

    public static int loops(LivingEntity target) {
        MobEffectInstance effect = target.getEffect(ModEffects.TANGLED);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    public static void add(LivingEntity target, int amount) {
        int total = Math.min(MAX, loops(target) + amount);
        target.addEffect(new MobEffectInstance(ModEffects.TANGLED, LIFETIME, total - 1, false, true, true));
    }

    /** Знімає всі петлі й повертає, скільки їх було. */
    public static int release(LivingEntity target) {
        int loops = loops(target);
        target.removeEffect(ModEffects.TANGLED);
        return loops;
    }
}
