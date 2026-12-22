package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.projectile.BeamEntity;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.rime.Frost;
import com.illia.bellwardens.technique.rust.Scrap;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки Інеєвого й Іржавого ладів. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RimeRustTests {
    private static final int FLOOR = 2;

    private RimeRustTests() {}

    private static ServerPlayer warden(GameTestHelper helper, Attunement attunement) {
        ServerPlayer player = CoreTests.player(helper);
        Vec3 spot = helper.absoluteVec(new Vec3(8.5, FLOOR, 3.5));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.setYHeadRot(0);
        WardenData data = WardenData.get(player);
        data.setAttunement(attunement);
        data.setLevel(20);
        data.setEnergy(data.maxEnergy());
        return player;
    }

    private static Husk target(GameTestHelper helper, double x, double z) {
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(x, FLOOR, z));
        husk.targetSelector.removeAllGoals(goal -> true);
        husk.goalSelector.removeAllGoals(goal -> true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        husk.setHealth(200);
        return husk;
    }

    private static void cast(GameTestHelper helper, ServerPlayer player, Ability ability) {
        WardenData.get(player).clearCooldowns();
        WardenData.get(player).setEnergy(WardenData.get(player).maxEnergy());
        helper.assertTrue(AbilityExecutor.tryCast(player, ability.slot()), "cast must start: " + ability.id());
        for (int i = 0; i < ability.stats().castTime(); i++) {
            AbilityExecutor.tick(player);
        }
    }

    private static <T extends Entity> List<T> near(ServerPlayer player, Class<T> type) {
        return player.level().getEntitiesOfClass(type, player.getBoundingBox().inflate(14));
    }

    @GameTest(template = "arena")
    public static void rimeAndRustAreComplete(GameTestHelper helper) {
        for (Attunement attunement : List.of(Attunement.RIME, Attunement.RUST)) {
            helper.assertTrue(attunement.isAvailable(), attunement + " must be available");
            helper.assertValueEqual(ModAbilities.of(attunement).size(), 5, attunement + " abilities");
            for (Ability ability : ModAbilities.of(attunement)) {
                helper.assertTrue(ability.stats().cost() > 0 && ability.stats().cooldown() > 0, "stats of " + ability.id());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void fernLeavesPatternAndPower(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RIME);
        Husk husk = target(helper, 8.5, 8.5);
        cast(helper, player, ModAbilities.FERN.get());
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(husk.getHealth() < 200 && husk.hasEffect(ModEffects.CHILLED), "fern must hurt and chill");
            helper.assertTrue(Frost.steps(player) >= 2, "pattern must give power, patches " + Frost.patches(player).size());
            helper.assertTrue(ModAbilities.FERN.get().powerFactor(player) > 1.1f, "power must grow");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void iciclesFallOnlyBelowEaves(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RIME);
        Husk below = target(helper, 8.5, 9.5);
        Husk beside = target(helper, 13.8, 14);
        cast(helper, player, ModAbilities.EAVES.get());
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(below.getHealth() < 200 - 6, "icicles must fall, health " + below.getHealth());
            helper.assertValueEqual(beside.getHealth(), 200f, "foe outside is safe");
            helper.assertFalse(Frost.patches(player).isEmpty(), "broken icicles leave frost");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void hoarfrostChillsButNeverFreezes(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RIME);
        Husk husk = target(helper, 8.5, 6);
        cast(helper, player, ModAbilities.HOARFROST.get());
        for (int i = 0; i < 9; i++) {
            husk.invulnerableTime = 0;
            husk.hurt(helper.getLevel().damageSources().playerAttack(player), 2);
        }
        helper.assertValueEqual(husk.getEffect(ModEffects.CHILLED).getAmplifier(), 3, "deepest chill");
        helper.assertTrue(husk.getAttributeValue(Attributes.MOVEMENT_SPEED) > husk.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * 0.45, "foe still walks");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void blizzardDropsArrowsAndPushes(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RIME);
        Husk husk = target(helper, 8.5, 7);
        double start = husk.getZ();
        cast(helper, player, ModAbilities.BLIZZARD.get());
        Arrow arrow = new Arrow(helper.getLevel(), husk, new ItemStack(Items.ARROW), null);
        helper.runAtTickTime(3, () -> {
            Vec3 from = helper.absoluteVec(new Vec3(7, FLOOR + 1.5, 13));
            arrow.moveTo(from.x, from.y, from.z);
            arrow.setDeltaMovement(0, 0.05, -1.2);
            helper.getLevel().addFreshEntity(arrow);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(husk.getHealth() < 200 && husk.getZ() > start + 0.5, "storm must push the foe away");
            helper.assertTrue(arrow.getZ() > player.getZ() + 0.8, "arrow must fall inside the storm");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void icebreakerUsesUpPattern(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RIME);
        Husk crossed = target(helper, 6, 9);
        Husk single = target(helper, 12, 9);
        Husk outside = target(helper, 9, 14);
        for (double side = -1.2; side <= 1.3; side += 1.2) {
            Frost.draw(player, crossed.position().add(side, 0, 0), 0);
        }
        Frost.draw(player, single.position(), 0);
        helper.runAtTickTime(2, () -> {
            cast(helper, player, ModAbilities.ICEBREAKER.get());
            helper.assertTrue(crossed.getHealth() < single.getHealth() && single.getHealth() < 200, "crossing leaves hit harder");
            helper.assertValueEqual(outside.getHealth(), 200f, "no frost, no spikes");
            helper.assertTrue(Frost.patches(player).isEmpty(), "pattern is used up");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void magnetPullsMetalOnly(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RUST);
        Husk struck = target(helper, 8.5, 9.5);
        Husk armored = target(helper, 12.5, 9.5);
        Husk bare = target(helper, 4.5, 9.5);
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        double barePlace = bare.getX();
        cast(helper, player, ModAbilities.MAGNET.get());
        ItemEntity item = helper.spawnItem(Items.IRON_NUGGET, 8.5f, FLOOR, 12f);
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(struck.getHealth() < 200 && struck.hasEffect(ModEffects.CORRODED), "horseshoe must hit");
            helper.assertTrue(armored.distanceTo(struck) < 2.4, "armor must be pulled, distance " + armored.distanceTo(struck));
            helper.assertTrue(Math.abs(bare.getX() - barePlace) < 0.3, "bare foe must stay");
            helper.assertTrue(item.isRemoved() || item.distanceTo(player) < 3, "items must fly to the owner");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 220)
    public static void beamLandsAndBlocksTheWay(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RUST);
        Husk husk = target(helper, 8.5, 9.5);
        cast(helper, player, ModAbilities.BEAM.get());
        BeamEntity beam = near(player, BeamEntity.class).getFirst();
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(husk.getHealth() < 200 && husk.hasEffect(ModEffects.STAGGER), "beam must strike");
            helper.assertTrue(beam.canBeCollidedWith() && beam.getBoundingBox().getXsize() > 6.9, "beam lies across the way");
            Vec3 from = new Vec3(beam.getX() + 2, beam.getY() + 0.1, beam.getZ() - 2);
            Pig pig = EntityType.PIG.create(helper.getLevel());
            pig.moveTo(from.x, from.y, from.z);
            pig.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, 4));
            helper.assertTrue(pig.getZ() < beam.getZ(), "beam must stop walkers");
        });
        helper.runAtTickTime(180, () -> {
            helper.assertTrue(beam.isRemoved(), "beam must fall apart");
            helper.assertValueEqual(Scrap.count(player), 1, "it returns scrap");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void corrosionWeakensArmorAndScrapPays(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RUST);
        Husk ahead = target(helper, 8.5, 8);
        Husk behind = target(helper, 8.5, 1.5);
        ahead.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        helper.runAtTickTime(3, () -> {
            double armor = ahead.getAttributeValue(Attributes.ARMOR);
            for (int i = 0; i < 4; i++) {
                ahead.invulnerableTime = 0;
                ahead.hurt(helper.getLevel().damageSources().playerAttack(player), 3);
            }
            helper.assertValueEqual(Scrap.count(player), 4, "scrap from metal");
            helper.assertTrue(Math.abs(ModAbilities.CORROSION.get().costFactor(player) - 0.4f) < 0.01f, "scrap must pay");
            cast(helper, player, ModAbilities.CORROSION.get());
            helper.assertValueEqual(Scrap.count(player), 1, "three pieces spent");
            helper.assertTrue(ahead.getAttributeValue(Attributes.ARMOR) < armor * 0.7, "armor must weaken");
            helper.assertFalse(behind.hasEffect(ModEffects.CORRODED), "dust flies only ahead");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void conveyorCarriesIntoRollers(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RUST);
        Husk husk = target(helper, 8.5, 7);
        double start = husk.getZ();
        cast(helper, player, ModAbilities.CONVEYOR.get());
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(husk.getZ() > start + 1.5, "belt must carry, moved " + (husk.getZ() - start));
            helper.assertValueEqual(husk.getHealth(), 200f, "belt itself is harmless");
        });
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < 200, "rollers must crush"));
    }

    @GameTest(template = "arena", timeoutTicks = 200, skyAccess = true)
    public static void craneCarriesAndDrops(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.RUST);
        Husk husk = target(helper, 8.5, 8.5);
        double floor = husk.getY();
        cast(helper, player, ModAbilities.CRANE.get());
        helper.runAtTickTime(26, () -> {
            helper.assertTrue(husk.getY() > floor + 2.5, "hook must lift, height " + (husk.getY() - floor));
            helper.assertValueEqual(husk.getHealth(), 200f, "no harm in the air");
        });
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < 200 - 10 && husk.onGround() && Scrap.count(player) == 1, "foe must be dropped"));
    }
}
