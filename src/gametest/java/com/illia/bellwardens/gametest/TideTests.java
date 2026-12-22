package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.AttunementRitual;
import com.illia.bellwardens.technique.tide.TideCycle;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки рушія здібностей, Припливного ладу та ритуалу. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TideTests {
    /** Висота, на якій стоять істоти: гра ставить підлогу шаблону на висоту 1. */
    private static final int FLOOR = 2;

    private TideTests() {}

    /** Гравець біля краю майданчика, дивиться вздовж осі Z, з великим запасом відгону. */
    private static ServerPlayer tideWarden(GameTestHelper helper) {
        ServerPlayer player = CoreTests.player(helper);
        Vec3 spot = helper.absoluteVec(new Vec3(8.5, FLOOR, 3.5));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.setYHeadRot(0);
        WardenData data = WardenData.get(player);
        data.setAttunement(Attunement.TIDE);
        data.setLevel(20);
        data.setEnergy(data.maxEnergy());
        return player;
    }

    private static Husk target(GameTestHelper helper, double x, double z) {
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(x, FLOOR, z));
        husk.setNoAi(false);
        husk.targetSelector.removeAllGoals(goal -> true);
        husk.goalSelector.removeAllGoals(goal -> true);
        return husk;
    }

    /** Пропускає час жесту: у гравця без мережі подія тіку не спрацьовує. */
    private static void cast(GameTestHelper helper, ServerPlayer player, Ability ability) {
        helper.assertTrue(AbilityExecutor.tryCast(player, ability.slot()), "cast must start: " + ability.id());
        for (int i = 0; i < ability.stats().castTime(); i++) {
            AbilityExecutor.tick(player);
        }
        helper.assertTrue(WardenData.get(player).casting() == null, "cast must finish");
    }

    @GameTest(template = "arena")
    public static void statsAreLoadedForEveryAbility(GameTestHelper helper) {
        helper.assertValueEqual(ModAbilities.of(Attunement.TIDE).size(), 5, "tide abilities");
        for (Ability ability : ModAbilities.of(Attunement.TIDE)) {
            helper.assertTrue(ability.stats().cost() > 0 && ability.stats().cooldown() > 0, "stats of " + ability.id());
        }
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void costCooldownAndTideRhythm(GameTestHelper helper) {
        ServerPlayer player = tideWarden(helper);
        WardenData data = WardenData.get(player);
        Ability step = ModAbilities.HEAVY_STEP.get();
        float before = data.energy();
        boolean high = TideCycle.isHigh(helper.getLevel());
        cast(helper, player, step);
        float expected = step.stats().cost() * (high ? 1 : 0.75f) * (1 - data.control());
        helper.assertTrue(Math.abs(before - data.energy() - expected) < 0.01f, "cost " + (before - data.energy()));
        helper.assertValueEqual(data.cooldown(step.id()), Math.round(step.stats().cooldown() * (high ? 1 : 0.75f)), "cooldown");
        helper.assertFalse(AbilityExecutor.tryCast(player, step.slot()), "must wait for cooldown");
        for (int i = 0; i < step.stats().cooldown(); i++) {
            AbilityExecutor.tick(player);
        }
        helper.assertTrue(AbilityExecutor.tryCast(player, step.slot()), "ready again");
        data.setAttunement(null);
        helper.assertFalse(AbilityExecutor.tryCast(player, 0), "no attunement, no abilities");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void shoreWaveHurtsAndCarries(GameTestHelper helper) {
        ServerPlayer player = tideWarden(helper);
        Husk husk = target(helper, 8.5, 7.5);
        double startZ = husk.getZ();
        cast(helper, player, ModAbilities.SHORE_WAVE.get());
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "wave must hurt");
            helper.assertTrue(husk.getZ() - startZ > 2, "wave must carry, moved " + (husk.getZ() - startZ));
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "caster is safe");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void anchorHoldsTarget(GameTestHelper helper) {
        ServerPlayer player = tideWarden(helper);
        Husk husk = target(helper, 8.5, 8.5);
        Vec3 start = husk.position();
        Husk free = target(helper, 1.5, 13.5);
        Vec3 freeStart = free.position();
        cast(helper, player, ModAbilities.ANCHOR.get());
        helper.onEachTick(() -> {
            if (helper.getTick() > 10 && helper.getTick() < 60) {
                husk.setDeltaMovement(husk.getDeltaMovement().add(0.12, 0, 0));
                free.setDeltaMovement(free.getDeltaMovement().add(0.12, 0, 0));
            }
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "anchor must hurt");
            double moved = husk.position().distanceTo(start);
            helper.assertTrue(moved < 6, "chain must hold, moved " + moved);
            helper.assertTrue(free.position().distanceTo(freeStart) > moved + 1, "free foe must go farther");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void shallowsSlowFoesAndHelpCaster(GameTestHelper helper) {
        ServerPlayer player = tideWarden(helper);
        Husk near = target(helper, 8.5, 6.5);
        Husk far = target(helper, 8.5, 15.5);
        cast(helper, player, ModAbilities.SHALLOWS.get());
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(near.hasEffect(ModEffects.WADING), "foe inside must wade");
            helper.assertFalse(far.hasEffect(ModEffects.WADING), "foe outside is free");
            helper.assertFalse(player.hasEffect(ModEffects.WADING), "caster must not wade");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void heavyStepTurnsFallIntoSlam(GameTestHelper helper) {
        ServerPlayer player = tideWarden(helper);
        Husk husk = target(helper, 9.5, 4.5);
        player.causeFallDamage(8, 1, helper.getLevel().damageSources().fall());
        helper.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "normal fall does not slam");
        cast(helper, player, ModAbilities.HEAVY_STEP.get());
        player.causeFallDamage(8, 1, helper.getLevel().damageSources().fall());
        helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health after heavy fall");
        helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "slam must hurt");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void drownedBellTollsSeveralTimes(GameTestHelper helper) {
        ServerPlayer player = tideWarden(helper);
        Husk husk = target(helper, 8.5, 9.5);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        husk.setHealth(500);
        int[] hits = {0};
        float[] last = {500};
        cast(helper, player, ModAbilities.DROWNED_BELL.get());
        helper.onEachTick(() -> {
            if (husk.getHealth() < last[0]) {
                hits[0]++;
            }
            last[0] = husk.getHealth();
        });
        helper.runAtTickTime(130, () -> {
            helper.assertTrue(hits[0] >= 3 && hits[0] <= 4, "tolls " + hits[0]);
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void ritualNeedsBellAndShards(GameTestHelper helper) {
        ServerPlayer player = tideWarden(helper);
        WardenData data = WardenData.get(player);
        data.setAttunement(null);
        helper.setBlock(new BlockPos(8, FLOOR, 5), Blocks.BELL);
        BlockPos bell = helper.absolutePos(new BlockPos(8, FLOOR, 5));
        AttunementRitual.begin(player, bell);
        helper.assertFalse(AttunementRitual.choose(player, Attunement.TIDE), "no shards, no ritual");
        player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 5));
        helper.assertFalse(AttunementRitual.choose(player, Attunement.TIDE), "ritual must be started at a bell");
        for (Attunement attunement : Attunement.values()) {
            helper.assertTrue(attunement.isAvailable(), attunement + " must be ready to choose");
        }
        AttunementRitual.begin(player, bell);
        helper.assertTrue(AttunementRitual.choose(player, Attunement.TIDE), "ritual must work");
        helper.assertValueEqual(data.attunement(), Attunement.TIDE, "attunement");
        helper.assertValueEqual(player.getInventory().countItem(Items.AMETHYST_SHARD), 1, "shards left");
        var saved = WardenData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        helper.assertValueEqual(WardenData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().attunement(), Attunement.TIDE, "saved attunement");
        helper.succeed();
    }
}
