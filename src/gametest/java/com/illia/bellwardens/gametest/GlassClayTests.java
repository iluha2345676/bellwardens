package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.construct.MakitraEntity;
import com.illia.bellwardens.entity.projectile.BubbleEntity;
import com.illia.bellwardens.entity.projectile.PaneEntity;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.clay.ClayWork;
import com.illia.bellwardens.technique.glass.Shards;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки Склярського й Гончарного ладів. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GlassClayTests {
    private static final int FLOOR = 2;

    private GlassClayTests() {}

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
    public static void bothAttunementsAreComplete(GameTestHelper helper) {
        for (Attunement attunement : List.of(Attunement.GLASS, Attunement.CLAY)) {
            helper.assertTrue(attunement.isAvailable(), attunement + " must be available");
            helper.assertValueEqual(ModAbilities.of(attunement).size(), 5, attunement + " abilities");
            for (Ability ability : ModAbilities.of(attunement)) {
                helper.assertTrue(ability.stats().cost() > 0 && ability.stats().cooldown() > 0, "stats of " + ability.id());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void shardsStayAndSing(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.GLASS);
        Husk husk = target(helper, 8.5, 6.5);
        cast(helper, player, ModAbilities.SHARD_FAN.get());
        helper.runAtTickTime(30, () -> {
            int shards = Shards.count(husk);
            helper.assertTrue(shards >= 1, "shards in the foe: " + shards);
            float before = husk.getHealth();
            helper.assertTrue(before < 200, "fan must hurt");
            cast(helper, player, ModAbilities.SINGING_GLASS.get());
            helper.assertTrue(husk.getHealth() < before, "singing must hurt");
            helper.assertValueEqual(Shards.count(husk), 0, "shards must be spent");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void paneTurnsArrowsBack(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.GLASS);
        Husk shooter = target(helper, 8.5, 13.5);
        cast(helper, player, ModAbilities.PANE.get());
        helper.runAtTickTime(8, () -> {
            Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
            arrow.setOwner(shooter);
            arrow.setPos(shooter.getEyePosition().add(0, 0, -1));
            arrow.shoot(0, 0.02, -1, 2, 0);
            helper.getLevel().addFreshEntity(arrow);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(shooter.getHealth() < 200, "arrow must return to the shooter");
            helper.assertValueEqual(near(player, PaneEntity.class).getFirst().cracks(), 1, "one crack");
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "caster is safe");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void bubbleLiftsAndBursts(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.GLASS);
        Husk husk = target(helper, 8.5, 8.5);
        double ground = husk.getY();
        cast(helper, player, ModAbilities.BUBBLE.get());
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(husk.getY() > ground + 1.2, "foe must float, height " + (husk.getY() - ground));
            helper.assertValueEqual(husk.getHealth(), 200f, "no harm while it floats");
            husk.hurt(helper.getLevel().damageSources().generic(), 1);
        });
        helper.runAtTickTime(49, () -> {
            helper.assertTrue(near(player, BubbleEntity.class).isEmpty(), "a hit must burst the bubble");
            helper.assertTrue(husk.getHealth() < 199 && Shards.count(husk) > 0, "burst must hurt");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void lensCrawlsAndBurns(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.GLASS);
        Husk husk = target(helper, 8.5, 9.5);
        cast(helper, player, ModAbilities.LENS.get());
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < 195, "lens must burn"));
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void clayBakesAndCracks(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLAY);
        Husk husk = target(helper, 8.5, 8.5);
        cast(helper, player, ModAbilities.CLAY_LUMP.get());
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(ClayWork.layers(husk) >= 1, "clay must stick");
            cast(helper, player, ModAbilities.KILN.get());
        });
        helper.runAtTickTime(47, () -> {
            helper.assertTrue(husk.hasEffect(ModEffects.BAKED), "kiln must bake the clay");
            husk.invulnerableTime = 0;
            float before = husk.getHealth();
            husk.hurt(helper.getLevel().damageSources().playerAttack(player), 2);
            helper.assertTrue(before - husk.getHealth() > 5, "cracking must add damage, dealt " + (before - husk.getHealth()));
            helper.assertFalse(husk.hasEffect(ModEffects.BAKED), "shell must be gone");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void makitraFightsAndHardens(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLAY);
        Husk husk = target(helper, 8.5, 9.5);
        cast(helper, player, ModAbilities.MAKITRA.get());
        cast(helper, player, ModAbilities.MAKITRA.get());
        List<MakitraEntity> pots = near(player, MakitraEntity.class);
        helper.assertValueEqual(pots.size(), 1, "only one makitra");
        MakitraEntity makitra = pots.getFirst();
        helper.assertFalse(makitra.hurt(helper.getLevel().damageSources().playerAttack(player), 5), "owner cannot break it");
        makitra.fire();
        helper.assertValueEqual(makitra.getHealth(), 48f, "fired health");
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < 200, "makitra must attack");
            helper.assertTrue(ClayWork.layers(husk) > 0, "makitra must smear");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void wheelGathersFoes(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLAY);
        Husk middle = target(helper, 8.5, 9.5);
        Husk edge = target(helper, 11, 9.5);
        double start = edge.distanceTo(middle);
        cast(helper, player, ModAbilities.POTTERS_WHEEL.get());
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(edge.position().subtract(middle.position()).horizontalDistance() < start - 0.6, "wheel must gather");
            helper.assertTrue(ClayWork.layers(edge) > 0 && edge.getHealth() < 200, "wheel must smear and hurt");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void coatSmearsAttackerAndGroundIsCheaper(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLAY);
        Husk husk = target(helper, 8.5, 5);
        cast(helper, player, ModAbilities.CLAY_COAT.get());
        helper.assertTrue(player.getArmorValue() >= 4, "coat must give armor");
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        husk.doHurtTarget(player);
        helper.assertTrue(ClayWork.layers(husk) == 1, "attacker must be smeared");
        Ability lump = ModAbilities.CLAY_LUMP.get();
        BlockPos below = player.blockPosition().below();
        helper.getLevel().setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
        helper.assertValueEqual(lump.costFactor(player), 1f, "stone gives nothing");
        helper.getLevel().setBlockAndUpdate(below, Blocks.CLAY.defaultBlockState());
        helper.assertValueEqual(lump.costFactor(player), 0.75f, "clay is cheaper");
        helper.succeed();
    }
}
