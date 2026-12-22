package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.combat.CombatState;
import com.illia.bellwardens.combat.Combo;
import com.illia.bellwardens.combat.Dodge;
import com.illia.bellwardens.combat.Guard;
import com.illia.bellwardens.combat.HitStop;
import com.illia.bellwardens.combat.OnBeatStrike;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.registry.ModEffects;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки бою: комбо, удар у такт, блок, ривок, Друге дихання. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CombatTests {
    private static final int FLOOR = 2;

    private CombatTests() {}

    /** Боєць дивиться на південь (+Z) і завжди б'є повним замахом. */
    private static ServerPlayer fighter(GameTestHelper helper) {
        ServerPlayer player = CoreTests.player(helper);
        Vec3 spot = helper.absoluteVec(new Vec3(8.5, FLOOR, 6.5));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.setOnGround(true);
        player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1000);
        // Перші три секунди після входу гра не дає ранити гравця.
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.setOnGround(true);
        return player;
    }

    private static Husk target(GameTestHelper helper, double x, double z) {
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(x, FLOOR, z));
        husk.targetSelector.removeAllGoals(goal -> true);
        husk.goalSelector.removeAllGoals(goal -> true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        husk.setHealth(500);
        return husk;
    }

    private static void hit(ServerPlayer player, Husk husk) {
        husk.invulnerableTime = 0;
        player.attack(husk);
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void beatHitsOnlyInTime(GameTestHelper helper) {
        ServerPlayer player = fighter(helper);
        Husk husk = target(helper, 8.5, 8.5);
        WardenData.get(player).setEnergy(50);
        hit(player, husk);
        helper.assertTrue(CombatState.get(player).isBeatRinging(), "a full hit must start the bell");
        float[] health = {husk.getHealth()};
        helper.runAfterDelay(2, () -> {
            OnBeatStrike.press(player);
            helper.assertValueEqual(husk.getHealth(), health[0], "too early press must not hurt");
            helper.assertValueEqual(CombatState.get(player).peal(), 0, "peal after a miss");
            helper.assertFalse(CombatState.get(player).isBeatRinging(), "a miss stops the bell");
            hit(player, husk);
            health[0] = husk.getHealth();
        });
        helper.runAfterDelay(11, () -> {
            OnBeatStrike.press(player);
            helper.assertTrue(husk.getHealth() < health[0], "on-beat press must hurt");
            helper.assertValueEqual(CombatState.get(player).peal(), 1, "peal after a hit");
            helper.assertTrue(WardenData.get(player).energy() >= 54, "energy comes back");
            helper.assertTrue(HitStop.isFrozen(husk), "target freezes");
        });
        helper.runAfterDelay(16, () -> {
            helper.assertFalse(HitStop.isFrozen(husk), "target must thaw");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void pealSpreadsAndCompletes(GameTestHelper helper) {
        ServerPlayer player = fighter(helper);
        Husk main = target(helper, 8.5, 8.5);
        Husk near = target(helper, 11, 8.5);
        Cow cow = helper.spawn(EntityType.COW, new Vec3(6.5, FLOOR, 8.5));
        int time = 0;
        for (int peal = 0; peal < OnBeatStrike.FULL_PEAL; peal++) {
            int expected = peal + 1;
            helper.runAfterDelay(time + 1, () -> hit(player, main));
            time += 1 + 9 - peal;
            helper.runAfterDelay(time, () -> {
                OnBeatStrike.press(player);
                helper.assertValueEqual(CombatState.get(player).peal(), expected % OnBeatStrike.FULL_PEAL, "peal");
                helper.assertValueEqual(near.getHealth() < 500, expected > 1, "neighbour is hurt from the second beat, now " + expected);
            });
        }
        helper.runAfterDelay(time + 2, () -> {
            helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "peaceful animals are spared");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void finisherDependsOnHits(GameTestHelper helper) {
        ServerPlayer player = fighter(helper);
        Husk husk = target(helper, 8.5, 8.5);
        hit(player, husk);
        helper.assertFalse(Combo.finish(player), "one hit is not a combo");
        hit(player, husk);
        float energy = WardenData.get(player).energy();
        float health = husk.getHealth();
        helper.assertTrue(Combo.finish(player), "two hits allow a finisher");
        helper.assertTrue(husk.getHealth() < health, "finisher must hurt");
        helper.assertTrue(WardenData.get(player).energy() < energy, "finisher costs energy");
        helper.assertFalse(husk.hasEffect(ModEffects.STAGGER), "swing does not stagger");
        helper.assertValueEqual(CombatState.get(player).comboHits(), 0, "combo resets");
        for (int i = 0; i < 4; i++) {
            hit(player, husk);
        }
        helper.assertTrue(Combo.finish(player), "four hits allow the great toll");
        helper.assertTrue(husk.hasEffect(ModEffects.STAGGER), "great toll staggers");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void guardParriesThenBlocksOnlyFront(GameTestHelper helper) {
        ServerPlayer player = fighter(helper);
        Husk front = target(helper, 8.5, 8.5);
        Husk back = target(helper, 8.5, 4.5);
        var generic = helper.getLevel().damageSources();
        Guard.begin(player);
        helper.assertFalse(player.hurt(generic.mobAttack(front), 10), "parry must cancel the hit");
        helper.assertValueEqual(player.getHealth(), 20f, "health after parry");
        helper.assertTrue(front.hasEffect(ModEffects.STAGGER), "attacker is staggered");
        helper.assertTrue(CombatState.get(player).isBeatRinging(), "parry starts the bell");
        helper.runAfterDelay(12, () -> {
            front.removeEffect(ModEffects.STAGGER);
            float energy = WardenData.get(player).energy();
            player.hurt(generic.mobProjectile(front, front), 10);
            helper.assertTrue(Math.abs(player.getHealth() - 16) < 0.01f, "blocked hit leaves 40%, health " + player.getHealth());
            helper.assertTrue(WardenData.get(player).energy() < energy, "blocking costs energy");
            player.invulnerableTime = 0;
            player.hurt(generic.mobProjectile(back, back), 10);
            helper.assertTrue(Math.abs(player.getHealth() - 6) < 0.01f, "back is open, health " + player.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void parryReturnsArrow(GameTestHelper helper) {
        ServerPlayer player = fighter(helper);
        Husk archer = target(helper, 8.5, 13.5);
        Arrow arrow = new Arrow(helper.getLevel(), archer, new ItemStack(Items.ARROW), null);
        arrow.setPos(player.getX(), player.getEyeY() - 0.2, player.getZ() + 3);
        arrow.setDeltaMovement(0, 0, -1.5);
        Guard.begin(player);
        helper.getLevel().addFreshEntity(arrow);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(arrow.getOwner() == player, "arrow must change its owner");
            helper.assertTrue(arrow.getDeltaMovement().z > 0 || archer.getHealth() < 500, "arrow must fly back");
            helper.assertValueEqual(player.getHealth(), 20f, "health");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void dodgeAvoidsHitsAndHasCooldown(GameTestHelper helper) {
        ServerPlayer player = fighter(helper);
        Husk husk = target(helper, 8.5, 8.5);
        helper.assertFalse(Dodge.tryDodge(player, 0, 0), "direction is required");
        helper.assertTrue(Dodge.tryDodge(player, 0, 1), "dodge must work");
        helper.assertTrue(player.getDeltaMovement().x > 0.9, "left of south is east, got " + player.getDeltaMovement());
        helper.assertFalse(player.hurt(helper.getLevel().damageSources().mobProjectile(husk, husk), 10), "dodge avoids the hit");
        helper.assertTrue(player.hurt(helper.getLevel().damageSources().magic(), 1), "magic has no source to dodge");
        helper.assertFalse(Dodge.tryDodge(player, 0, 1), "cooldown");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void secondBreathAwakensInSilenceAndHeals(GameTestHelper helper) {
        ServerPlayer player = fighter(helper);
        WardenData data = WardenData.get(player);
        kill(helper, player);
        helper.assertValueEqual(data.silentKills(), 0, "kills with resonance do not count");
        ResonanceManager.exhaust(player);
        for (int i = 0; i < 5; i++) {
            kill(helper, player);
        }
        helper.assertTrue(data.hasSecondBreath(), "five silent wins awaken it");
        ResonanceManager.clearExhaustion(player);

        data.setLevel(25);
        data.setEnergy(data.maxEnergy());
        data.setBurnout(1000);
        player.setHealth(2);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 2000));
        SecondBreath.toggle(player);
        breathe(player);
        float once = player.getHealth();
        helper.assertTrue(once > 6, "first breath heals, health " + once);
        helper.assertTrue(player.hasEffect(MobEffects.POISON), "first breath does not cure");
        breathe(player);
        helper.assertFalse(player.hasEffect(MobEffects.POISON), "second breath cures");
        breathe(player);
        helper.assertTrue(data.burnout() <= 600, "third breath shortens burnout, left " + data.burnout());
        helper.assertValueEqual(data.breathTicks(), 0, "ends after three breaths");
        float energy = data.energy();
        SecondBreath.toggle(player);
        helper.assertValueEqual(data.energy(), energy, "cooldown refuses a new start");

        data.clearCooldowns();
        SecondBreath.toggle(player);
        helper.assertTrue(data.breathTicks() > 0, "starts again");
        player.invulnerableTime = 0;
        player.hurt(helper.getLevel().damageSources().magic(), 1);
        helper.assertValueEqual(data.breathTicks(), 0, "a wound interrupts it");
        helper.succeed();
    }

    private static void breathe(ServerPlayer player) {
        for (int i = 0; i < SecondBreath.BREATH_TICKS; i++) {
            SecondBreath.tick(player);
        }
    }

    private static void kill(GameTestHelper helper, ServerPlayer player) {
        Husk husk = target(helper, 10.5, 10.5);
        husk.hurt(helper.getLevel().damageSources().playerAttack(player), 5000);
    }
}
