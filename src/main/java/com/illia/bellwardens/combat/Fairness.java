package com.illia.bellwardens.combat;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.registry.ModEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Чесний бій з людьми. Здібності дзвонаря розраховано на істот із великим здоров'ям, тож іншим гравцям вони шкодять слабше,
 * а приголомшення, шкаралупа й заглушення не можуть тримати гравця безперервно, хоч би хто їх накладав.
 */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class Fairness {
    /** Довше за це одне поновлюване заціпеніння не триває. */
    public static final int LONGEST_BIND = 100;

    /** Коли почалося й коли скінчилося останнє заціпеніння. */
    private static final class Bind {
        private long since;
        private long ended = Long.MIN_VALUE / 2;
    }

    private static final Map<Player, Map<Holder<MobEffect>, Bind>> BINDS = new WeakHashMap<>();

    private Fairness() {}

    private static boolean isBinding(Holder<MobEffect> effect) {
        return effect.is(ModEffects.STAGGER) || effect.is(ModEffects.BAKED) || effect.is(ModEffects.MUFFLED);
    }

    private static Bind bind(Player player, Holder<MobEffect> effect) {
        return BINDS.computeIfAbsent(player, key -> new HashMap<>()).computeIfAbsent(effect, key -> new Bind());
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player victim && event.getSource().getEntity() instanceof Player attacker && attacker != victim
                && (Targets.isAbility(event.getSource()) || event.getSource().is(Targets.PEAL))) {
            event.setAmount(event.getAmount() * ServerConfig.PVP_DAMAGE.get().floatValue());
        }
    }

    @SubscribeEvent
    public static void onApplicable(MobEffectEvent.Applicable event) {
        int respite = ServerConfig.BIND_RESPITE.get();
        if (respite == 0 || !(event.getEntity() instanceof Player player) || player.level().isClientSide() || !isBinding(event.getEffectInstance().getEffect())) {
            return;
        }
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        Bind bind = bind(player, effect);
        long now = player.level().getGameTime();
        boolean tooLong = player.hasEffect(effect) && now - bind.since > LONGEST_BIND;
        boolean tooSoon = !player.hasEffect(effect) && now - bind.ended < respite;
        if (tooLong || tooSoon) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide() && event.getOldEffectInstance() == null
                && isBinding(event.getEffectInstance().getEffect())) {
            bind(player, event.getEffectInstance().getEffect()).since = player.level().getGameTime();
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        end(event);
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        end(event);
    }

    private static void end(MobEffectEvent event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance != null && event.getEntity() instanceof Player player && !player.level().isClientSide() && isBinding(instance.getEffect())) {
            bind(player, instance.getEffect()).ended = player.level().getGameTime();
        }
    }
}
