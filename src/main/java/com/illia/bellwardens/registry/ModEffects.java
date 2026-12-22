package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.effect.BakedEffect;
import com.illia.bellwardens.effect.ChilledEffect;
import com.illia.bellwardens.effect.ClayCoatEffect;
import com.illia.bellwardens.effect.ClayedEffect;
import com.illia.bellwardens.effect.CorrodedEffect;
import com.illia.bellwardens.effect.ExhaustionEffect;
import com.illia.bellwardens.effect.ForwardingEffect;
import com.illia.bellwardens.effect.HeavyStepEffect;
import com.illia.bellwardens.effect.HoarfrostEffect;
import com.illia.bellwardens.effect.MuffledEffect;
import com.illia.bellwardens.effect.OiledEffect;
import com.illia.bellwardens.effect.ScrapEffect;
import com.illia.bellwardens.effect.ShardsEffect;
import com.illia.bellwardens.effect.SmokedEffect;
import com.illia.bellwardens.effect.StaggerEffect;
import com.illia.bellwardens.effect.StampedEffect;
import com.illia.bellwardens.effect.TangledEffect;
import com.illia.bellwardens.effect.WadingEffect;
import com.illia.bellwardens.effect.WaxedEffect;
import com.illia.bellwardens.effect.WoundEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр ефектів стану. */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Bellwardens.MOD_ID);

    public static final DeferredHolder<MobEffect, ExhaustionEffect> EXHAUSTION =
            EFFECTS.register("exhaustion", ExhaustionEffect::new);

    public static final DeferredHolder<MobEffect, HeavyStepEffect> HEAVY_STEP =
            EFFECTS.register("heavy_step", HeavyStepEffect::new);
    public static final DeferredHolder<MobEffect, WadingEffect> WADING =
            EFFECTS.register("wading", WadingEffect::new);

    public static final DeferredHolder<MobEffect, StaggerEffect> STAGGER =
            EFFECTS.register("stagger", StaggerEffect::new);

    public static final DeferredHolder<MobEffect, ShardsEffect> SHARDS =
            EFFECTS.register("shards", ShardsEffect::new);
    public static final DeferredHolder<MobEffect, ClayedEffect> CLAYED =
            EFFECTS.register("clayed", ClayedEffect::new);
    public static final DeferredHolder<MobEffect, BakedEffect> BAKED =
            EFFECTS.register("baked", BakedEffect::new);
    public static final DeferredHolder<MobEffect, ClayCoatEffect> CLAY_COAT =
            EFFECTS.register("clay_coat", ClayCoatEffect::new);

    public static final DeferredHolder<MobEffect, TangledEffect> TANGLED =
            EFFECTS.register("tangled", TangledEffect::new);
    public static final DeferredHolder<MobEffect, StampedEffect> STAMPED =
            EFFECTS.register("stamped", StampedEffect::new);
    public static final DeferredHolder<MobEffect, ForwardingEffect> FORWARDING =
            EFFECTS.register("forwarding", ForwardingEffect::new);

    public static final DeferredHolder<MobEffect, WoundEffect> WOUND =
            EFFECTS.register("wound", WoundEffect::new);
    public static final DeferredHolder<MobEffect, OiledEffect> OILED =
            EFFECTS.register("oiled", OiledEffect::new);
    public static final DeferredHolder<MobEffect, WaxedEffect> WAXED =
            EFFECTS.register("waxed", WaxedEffect::new);
    public static final DeferredHolder<MobEffect, SmokedEffect> SMOKED =
            EFFECTS.register("smoked", SmokedEffect::new);

    public static final DeferredHolder<MobEffect, ChilledEffect> CHILLED =
            EFFECTS.register("chilled", ChilledEffect::new);
    public static final DeferredHolder<MobEffect, HoarfrostEffect> HOARFROST =
            EFFECTS.register("hoarfrost", HoarfrostEffect::new);
    public static final DeferredHolder<MobEffect, ScrapEffect> SCRAP =
            EFFECTS.register("scrap", ScrapEffect::new);
    public static final DeferredHolder<MobEffect, CorrodedEffect> CORRODED =
            EFFECTS.register("corroded", CorrodedEffect::new);

    public static final DeferredHolder<MobEffect, MuffledEffect> MUFFLED =
            EFFECTS.register("muffled", MuffledEffect::new);

    private ModEffects() {}
}
