package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityStats;
import com.illia.bellwardens.combat.Fairness;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Перевіряє числа балансу й захист гравців у бою між собою. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BalanceTests {
    private BalanceTests() {}

    /** Кожна здібність має числа, а її ціна по кишені новачкові. Обшир коштує дорожче за будь-що інше. */
    @GameTest(template = "arena", batch = "balance1")
    public static void everyAbilityHasSaneNumbers(GameTestHelper helper) {
        for (Attunement attunement : Attunement.values()) {
            helper.assertValueEqual(ModAbilities.of(attunement).size(), 5, "Здібностей у ладу " + attunement);
            for (Ability ability : ModAbilities.of(attunement)) {
                AbilityStats stats = ability.stats();
                String name = ability.id() + " " + stats;
                helper.assertTrue(stats.cost() >= 8 && stats.cost() <= 60, "Ціна поза межами: " + name);
                helper.assertTrue(stats.cooldown() >= 40 && stats.cooldown() <= 1200, "Перезарядка поза межами: " + name);
                helper.assertTrue(stats.damage() >= 0 && stats.damage() <= 15, "Шкода поза межами: " + name);
                helper.assertTrue(stats.castTime() <= 20, "Надто довгий жест: " + name);
            }
        }
        helper.succeed();
    }

    /** Здібність ранить гравця слабше, ніж істоту, а звичайний удар лишається як був. */
    @GameTest(template = "arena", timeoutTicks = 120, batch = "balance2")
    public static void abilitiesHurtPlayersLess(GameTestHelper helper) {
        ServerPlayer caster = CoreTests.player(helper);
        ServerPlayer rival = CoreTests.player(helper);
        WardenData.get(caster).setAttunement(Attunement.TIDE);
        // Щойно створений гравець невразливий три секунди.
        helper.runAtTickTime(70, () -> {
            // Перевірковий сервер забороняє бій між гравцями, а цій перевірці він потрібен.
            helper.getLevel().getServer().setPvpAllowed(true);
            DamageSource ability = source(caster, Attunement.TIDE.getSerializedName());
            float lost = lost(rival, ability, 8);
            float wanted = 8 * ServerConfig.PVP_DAMAGE.get().floatValue();
            helper.assertTrue(Math.abs(lost - wanted) < 0.01f, "Здібність забрала " + lost + " замість " + wanted);
            float plain = lost(rival, caster.damageSources().playerAttack(caster), 8);
            helper.assertTrue(Math.abs(plain - 8) < 0.01f, "Звичайний удар змінився: " + plain);
            Husk husk = helper.spawn(EntityType.HUSK, new Vec3(8.5, 2, 8.5));
            husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
            float mob = lost(husk, ability, 8);
            helper.assertTrue(Math.abs(mob - 8) < 0.01f, "Істоті завдано " + mob);
            helper.succeed();
        });
    }

    private static DamageSource source(ServerPlayer caster, String name) {
        ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, Bellwardens.id(name));
        return new DamageSource(caster.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), caster);
    }

    private static float lost(LivingEntity target, DamageSource source, float amount) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        target.hurt(source, amount);
        return target.getMaxHealth() - target.getHealth();
    }

    /** Гравця не можна тримати приголомшеним без перерви, а істоту можна. */
    @GameTest(template = "arena", timeoutTicks = 200, batch = "balance3")
    public static void playersCannotBeStunLocked(GameTestHelper helper) {
        ServerPlayer player = CoreTests.player(helper);
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(8.5, 2, 8.5));
        MobEffectInstance stun = new MobEffectInstance(ModEffects.STAGGER, 40);
        helper.assertTrue(player.addEffect(new MobEffectInstance(stun)), "Перше приголомшення мало подіяти");
        player.removeEffect(ModEffects.STAGGER);
        helper.assertFalse(player.addEffect(new MobEffectInstance(stun)), "Друге приголомшення подіяло одразу");
        helper.assertTrue(husk.addEffect(new MobEffectInstance(stun)), "Істоту не приголомшено");
        husk.removeEffect(ModEffects.STAGGER);
        helper.assertTrue(husk.addEffect(new MobEffectInstance(stun)), "Захист дістався й істоті");
        helper.runAtTickTime(ServerConfig.BIND_RESPITE.get() + 5, () -> {
            helper.assertTrue(player.addEffect(new MobEffectInstance(ModEffects.STAGGER, 400)), "Після перепочинку приголомшення мало подіяти");
        });
        helper.runAtTickTime(ServerConfig.BIND_RESPITE.get() + Fairness.LONGEST_BIND + 10, () -> {
            helper.assertFalse(player.addEffect(new MobEffectInstance(ModEffects.STAGGER, 800)), "Приголомшення поновлюється без кінця");
            helper.succeed();
        });
    }
}
