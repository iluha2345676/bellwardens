package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.construct.AlarmClockEntity;
import com.illia.bellwardens.entity.projectile.CuckooEntity;
import com.illia.bellwardens.entity.projectile.GearEntity;
import com.illia.bellwardens.entity.projectile.PendulumEntity;
import com.illia.bellwardens.entity.projectile.SwarmEntity;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.clock.Spring;
import com.illia.bellwardens.technique.hive.Swarm;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки Годинникового й Пасічницького ладів. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ClockHiveTests {
    private static final int FLOOR = 2;

    private ClockHiveTests() {}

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
    public static void clockAndHiveAreComplete(GameTestHelper helper) {
        for (Attunement attunement : List.of(Attunement.CLOCK, Attunement.HIVE)) {
            helper.assertTrue(attunement.isAvailable(), attunement + " must be available");
            helper.assertValueEqual(ModAbilities.of(attunement).size(), 5, attunement + " abilities");
            for (Ability ability : ModAbilities.of(attunement)) {
                helper.assertTrue(ability.stats().cost() > 0 && ability.stats().cooldown() > 0, "stats of " + ability.id());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void hitsWindSpringAndMachineTakesIt(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLOCK);
        Husk husk = target(helper, 8.5, 6);
        for (int i = 0; i < 6; i++) {
            husk.invulnerableTime = 0;
            husk.hurt(helper.getLevel().damageSources().playerAttack(player), 3);
        }
        helper.assertValueEqual(Spring.coils(player), Spring.MAX, "coils after six hits");
        cast(helper, player, ModAbilities.OIL.get());
        helper.assertValueEqual(Spring.coils(player), 0, "machine must take the spring");
        helper.assertTrue(player.getEffect(ModEffects.OILED).getDuration() > ModAbilities.OIL.get().stats().duration() * 1.7, "wound oil lasts longer");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void gearHitsAndBouncesOffWall(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLOCK);
        for (int x = 6; x <= 11; x++) {
            helper.setBlock(new BlockPos(x, FLOOR, 12), Blocks.STONE);
            helper.setBlock(new BlockPos(x, FLOOR + 1, 12), Blocks.STONE);
        }
        Husk husk = target(helper, 8.5, 8.5);
        cast(helper, player, ModAbilities.GEAR.get());
        helper.assertValueEqual(near(player, GearEntity.class).size(), 1, "gear");
        GearEntity gear = near(player, GearEntity.class).getFirst();
        helper.runAtTickTime(12, () -> helper.assertTrue(husk.getHealth() < 200, "gear must hit"));
        helper.runAtTickTime(35, () -> {
            helper.assertTrue(gear.getDeltaMovement().z < 0, "gear must bounce back, speed " + gear.getDeltaMovement());
            helper.assertTrue(helper.relativeVec(gear.position()).y < FLOOR + 0.6, "gear must stay on the floor");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void pendulumSwingsAcross(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLOCK);
        player.setXRot(16);
        Husk side = target(helper, 6.5, 9.2);
        cast(helper, player, ModAbilities.PENDULUM.get());
        PendulumEntity pendulum = near(player, PendulumEntity.class).getFirst();
        side.teleportTo(pendulum.getX() - 2, pendulum.getY(), pendulum.getZ());
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(side.getHealth() < 200, "weight must hit beside the frame");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void cuckooPecksInTurnAndReturns(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLOCK);
        Husk left = target(helper, 6, 9);
        Husk right = target(helper, 11, 9);
        cast(helper, player, ModAbilities.CUCKOO.get());
        float spent = WardenData.get(player).energy();
        helper.succeedWhen(() -> {
            helper.assertTrue(left.getHealth() < 200 && right.getHealth() < 200, "both foes must be pecked");
            helper.assertTrue(near(player, CuckooEntity.class).isEmpty(), "bird must come home");
            helper.assertTrue(WardenData.get(player).energy() > spent, "bird must bring energy");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void alarmRunsRingsAndRewinds(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.CLOCK);
        player.setXRot(50);
        Husk husk = target(helper, 12.5, 13.5);
        cast(helper, player, ModAbilities.ALARM.get());
        AlarmClockEntity clock = near(player, AlarmClockEntity.class).getFirst();
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(clock.distanceTo(husk) < 3, "clock must run to the foe, distance " + clock.distanceTo(husk));
            helper.assertValueEqual(husk.getHealth(), 200f, "no ring yet");
        });
        helper.runAtTickTime(86, () -> {
            helper.assertTrue(husk.getHealth() < 190 && husk.hasEffect(ModEffects.STAGGER), "ring must hurt and stagger");
            helper.succeed();
        });
    }

    /** Гравець без мережі сам не тікає, тому рій до нього саджаємо вручну. */
    private static SwarmEntity fullSwarm(ServerPlayer player) {
        SwarmEntity swarm = SwarmEntity.create(player);
        swarm.add(Swarm.MAX);
        player.level().addFreshEntity(swarm);
        return swarm;
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void stingSpendsBeesAndSwarmRegrows(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.HIVE);
        SwarmEntity swarm = fullSwarm(player);
        Husk husk = target(helper, 8.5, 9.5);
        cast(helper, player, ModAbilities.STING.get());
        helper.assertValueEqual(swarm.bees(), Swarm.MAX - 3, "three bees leave");
        helper.runAtTickTime(35, () -> helper.assertTrue(husk.getHealth() < 200 - 9, "three stings, health " + husk.getHealth()));
        helper.succeedWhen(() -> helper.assertTrue(swarm.bees() > Swarm.MAX - 3, "swarm must regrow"));
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void smokeCalmsFoes(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.HIVE);
        Husk husk = target(helper, 8.5, 8.5);
        husk.setTarget(player);
        cast(helper, player, ModAbilities.SMOKER.get());
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(husk.hasEffect(ModEffects.SMOKED), "smoke must reach the foe");
            helper.assertTrue(husk.getTarget() == null, "foe must forget its prey");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void waxCellsSoftenHitsOneByOne(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.HIVE);
        Husk husk = target(helper, 8.5, 5);
        cast(helper, player, ModAbilities.COMB.get());
        Vec3 spot = player.position();
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.invulnerableTime = 0;
        player.hurt(helper.getLevel().damageSources().mobProjectile(husk, husk), 10);
        helper.assertTrue(player.getHealth() > player.getMaxHealth() - 3.1f, "cell must soften the hit, health " + player.getHealth());
        helper.assertValueEqual(player.getEffect(ModEffects.WAXED).getAmplifier(), 1, "two cells left");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void harvestBringsHoneyFromFoeAndFlower(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.HIVE);
        SwarmEntity swarm = fullSwarm(player);
        helper.setBlock(new BlockPos(5, FLOOR - 1, 5), Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(5, FLOOR, 5), Blocks.DANDELION);
        Husk husk = target(helper, 8.5, 8.5);
        player.setHealth(8);
        cast(helper, player, ModAbilities.HARVEST.get());
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < 200, "a bee must visit the foe");
            helper.assertTrue(player.getHealth() >= 8 + 4 * 1.5f, "four loads of honey, health " + player.getHealth());
            helper.assertValueEqual(swarm.bees(), Swarm.MAX, "bees must come home");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 220)
    public static void swarmHopsToNeighbour(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.HIVE);
        Husk first = target(helper, 8.5, 8.5);
        Husk second = target(helper, 11.5, 11);
        cast(helper, player, ModAbilities.SWARMING.get());
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(first.getHealth() < 200 - 6, "swarm must sting the first foe");
            helper.assertValueEqual(second.getHealth(), 200f, "neighbour still waits");
        });
        helper.succeedWhen(() -> helper.assertTrue(second.getHealth() < 200 - 6, "swarm must move on"));
    }
}
