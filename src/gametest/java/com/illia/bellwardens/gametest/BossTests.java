package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.boss.ClassroomEntity;
import com.illia.bellwardens.entity.boss.FairTentEntity;
import com.illia.bellwardens.entity.boss.FieldWatchEntity;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.boss.SilentEntity;
import com.illia.bellwardens.entity.boss.SwitchmanEntity;
import com.illia.bellwardens.expanse.BossArena;
import com.illia.bellwardens.expanse.BossArenas;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.expanse.StationTerrain;
import com.illia.bellwardens.item.ReminderItem;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.shard.ShardItem;
import com.illia.bellwardens.technique.Attunement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки босів: розділи, прийоми, обшири, правила кожного простору, нагороди. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BossTests {
    private static final int FLOOR = 2;

    private BossTests() {}

    /** Бос, який сам не шукає цілей і вже готовий битися. */
    private static GreatPromise boss(GameTestHelper helper, PromiseKind kind, double x, double z) {
        GreatPromise boss = helper.spawn(ModEntities.PROMISES.get(kind).get(), new Vec3(x, FLOOR, z));
        boss.targetSelector.removeAllGoals(goal -> true);
        return boss;
    }

    private static Villager victim(GameTestHelper helper, double x, double z) {
        Villager victim = helper.spawn(EntityType.VILLAGER, new Vec3(x, FLOOR, z));
        victim.goalSelector.removeAllGoals(goal -> true);
        victim.getBrain().removeAllBehaviors();
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(600);
        victim.setHealth(600);
        return victim;
    }

    private static boolean hurt(LivingEntity victim) {
        return victim.getHealth() < victim.getMaxHealth();
    }

    private static ServerPlayer warden(GameTestHelper helper, double x, double z) {
        ServerPlayer player = CoreTests.player(helper);
        Vec3 spot = helper.absoluteVec(new Vec3(x, FLOOR, z));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900);
        player.setHealth(900);
        WardenData data = WardenData.get(player);
        data.setAttunement(Attunement.TIDE);
        data.setLevel(25);
        data.setEnergy(data.maxEnergy());
        return player;
    }

    /** Боса поранено до кінця першого розділу: він має відкрити обшир. */
    private static GreatPromise duel(GameTestHelper helper, PromiseKind kind, ServerPlayer player) {
        GreatPromise boss = boss(helper, kind, 7.5, 7.5);
        boss.finishChapter();
        return boss;
    }

    /** Бос усередині обширу. Після переходу це вже інший об'єкт. */
    private static GreatPromise inside(ServerPlayer player) {
        BossArena arena = BossArenas.at(player);
        return arena == null ? null : arena.level().getEntitiesOfClass(GreatPromise.class, ExpanseDimension.bounds(arena.center()))
                .stream().findFirst().orElse(null);
    }

    private static BlockPos at(BossArena arena, BlockPos offset) {
        return arena.center().offset(offset);
    }

    private static void finish(GameTestHelper helper, ServerPlayer player) {
        GreatPromise boss = inside(player);
        if (boss != null) {
            boss.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40, batch = "boss1")
    public static void everyPromiseHasLootAndReminder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (PromiseKind kind : PromiseKind.values()) {
            GreatPromise boss = ModEntities.PROMISES.get(kind).get().create(level);
            helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(boss.getLootTable()) != LootTable.EMPTY, "No loot: " + kind);
            helper.assertTrue(level.getRecipeManager().byKey(Bellwardens.id("reminder_" + kind.getSerializedName())).isPresent(), "No recipe: " + kind);
            helper.assertTrue(boss.canBreatheUnderwater(), "It can drown: " + kind);
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40, batch = "boss2")
    public static void fulfilledPromisesSurviveSaving(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 3.5);
        WardenData data = WardenData.get(player);
        data.bestiary().addFulfilled(PromiseKind.SILENT);
        var tag = WardenData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        WardenData loaded = WardenData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        helper.assertTrue(loaded.bestiary().fulfilled(PromiseKind.SILENT) == 1, "The fulfilled promise was not saved");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "boss3")
    public static void chapterCannotBeSkipped(GameTestHelper helper) {
        GreatPromise boss = boss(helper, PromiseKind.FIELD_WATCH, 7.5, 7.5);
        boss.hurt(boss.damageSources().magic(), 5000);
        helper.assertTrue(boss.isAlive() && boss.getHealth() >= boss.getMaxHealth() * 0.66f, "One blow ended the fight");
        helper.succeedWhen(() -> helper.assertTrue(boss.chapter() == 2 && boss.isGathering(), "The second chapter did not start"));
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "boss4")
    public static void killCommandEndsAnyBoss(GameTestHelper helper) {
        GreatPromise boss = boss(helper, PromiseKind.FAIR, 7.5, 7.5);
        boss.kill();
        helper.succeedWhen(() -> helper.assertTrue(boss.isRemoved(), "Kill did not remove the boss"));
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "boss5")
    public static void fieldWatchHurts(GameTestHelper helper) {
        GreatPromise boss = boss(helper, PromiseKind.FIELD_WATCH, 7.5, 4.5);
        Villager victim = victim(helper, 7.5, 8.5);
        boss.setTarget(victim);
        Set<String> used = new HashSet<>();
        helper.onEachTick(() -> {
            if (boss.stage() == GreatPromise.Stage.ACT) {
                used.add(boss.move());
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim) && used.size() >= 2, "Moves used: " + used + ", hurt: " + hurt(victim)));
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "boss6")
    public static void fairHurts(GameTestHelper helper) {
        GreatPromise boss = boss(helper, PromiseKind.FAIR, 7.5, 4.5);
        Villager victim = victim(helper, 7.5, 10.5);
        boss.setTarget(victim);
        Set<String> used = new HashSet<>();
        helper.onEachTick(() -> {
            if (boss.stage() == GreatPromise.Stage.ACT) {
                used.add(boss.move());
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim) && used.size() >= 2, "Moves used: " + used + ", hurt: " + hurt(victim)));
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "boss7")
    public static void switchmanHurts(GameTestHelper helper) {
        GreatPromise boss = boss(helper, PromiseKind.SWITCHMAN, 7.5, 4.5);
        Villager victim = victim(helper, 7.5, 9.5);
        boss.setTarget(victim);
        Set<String> used = new HashSet<>();
        helper.onEachTick(() -> {
            if (boss.stage() == GreatPromise.Stage.ACT) {
                used.add(boss.move());
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim) && used.size() >= 2, "Moves used: " + used + ", hurt: " + hurt(victim)));
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "boss8")
    public static void classroomHurts(GameTestHelper helper) {
        GreatPromise boss = boss(helper, PromiseKind.CLASSROOM, 7.5, 4.5);
        Villager victim = victim(helper, 7.5, 10.5);
        boss.setTarget(victim);
        Set<String> used = new HashSet<>();
        helper.onEachTick(() -> {
            if (boss.stage() == GreatPromise.Stage.ACT) {
                used.add(boss.move());
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim) && used.size() >= 2, "Moves used: " + used + ", hurt: " + hurt(victim)));
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "boss9")
    public static void silentHurts(GameTestHelper helper) {
        GreatPromise boss = boss(helper, PromiseKind.SILENT, 7.5, 4.5);
        Villager victim = victim(helper, 7.5, 9.5);
        boss.setTarget(victim);
        Set<String> used = new HashSet<>();
        helper.onEachTick(() -> {
            if (boss.stage() == GreatPromise.Stage.ACT) {
                used.add(boss.move());
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim) && used.size() >= 2, "Moves used: " + used + ", hurt: " + hurt(victim)));
    }

    @GameTest(template = "arena", timeoutTicks = 200, batch = "boss10")
    public static void lanternNoticesOnlyThoseInLight(GameTestHelper helper) {
        FieldWatchEntity boss = (FieldWatchEntity) boss(helper, PromiseKind.FIELD_WATCH, 7.5, 2.5);
        ServerPlayer player = warden(helper, 7.5, 11.5);
        Vec3 spot = player.position();
        helper.getLevel().setBlockAndUpdate(player.blockPosition().below(), Blocks.FARMLAND.defaultBlockState());
        helper.getLevel().setBlock(player.blockPosition(), Blocks.WHEAT.defaultBlockState(), 2);
        helper.assertFalse(FieldWatchEntity.isHidden(player), "Standing in wheat should not hide");
        player.setShiftKeyDown(true);
        helper.assertTrue(FieldWatchEntity.isHidden(player), "Crouching in wheat should hide");
        helper.assertTrue(spot.distanceTo(boss.position()) < FieldWatchEntity.SIGHT, "The test is too far");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 260, batch = "boss11")
    public static void fieldExpanseTakesFightersAndReturnsThem(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.FIELD_WATCH, player);
        Vec3 home = player.position();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null, "The expanse did not open"))
                .thenExecute(() -> {
                    BossArena arena = BossArenas.at(player);
                    helper.assertTrue(arena.kind() == PromiseKind.FIELD_WATCH && inside(player).chapter() == 2, "Wrong expanse");
                    helper.assertTrue(ExpanseDimension.isInside(arena.center(), player.position()), "The player is outside");
                    helper.assertFalse(player.isInWall(), "The player is stuck in a block");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(inside(player) != null, "The fight ended by itself");
                    inside(player).discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(player.level() == helper.getLevel() && player.position().distanceTo(home) < 2, "The player did not return"))
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 260, batch = "boss12")
    public static void fairExpanseTakesFightersAndReturnsThem(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.FAIR, player);
        Vec3 home = player.position();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null, "The expanse did not open"))
                .thenExecute(() -> {
                    BossArena arena = BossArenas.at(player);
                    helper.assertTrue(arena.kind() == PromiseKind.FAIR && inside(player).chapter() == 2, "Wrong expanse");
                    helper.assertTrue(ExpanseDimension.isInside(arena.center(), player.position()), "The player is outside");
                    helper.assertFalse(player.isInWall(), "The player is stuck in a block");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(inside(player) != null, "The fight ended by itself");
                    inside(player).discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(player.level() == helper.getLevel() && player.position().distanceTo(home) < 2, "The player did not return"))
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 260, batch = "boss13")
    public static void classroomExpanseTakesFightersAndReturnsThem(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.CLASSROOM, player);
        Vec3 home = player.position();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null, "The expanse did not open"))
                .thenExecute(() -> {
                    BossArena arena = BossArenas.at(player);
                    helper.assertTrue(arena.kind() == PromiseKind.CLASSROOM && inside(player).chapter() == 2, "Wrong expanse");
                    helper.assertTrue(ExpanseDimension.isInside(arena.center(), player.position()), "The player is outside");
                    helper.assertFalse(player.isInWall(), "The player is stuck in a block");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(inside(player) != null, "The fight ended by itself");
                    inside(player).discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(player.level() == helper.getLevel() && player.position().distanceTo(home) < 2, "The player did not return"))
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 260, batch = "boss14")
    public static void stationExpanseTakesFightersAndReturnsThem(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.SWITCHMAN, player);
        Vec3 home = player.position();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null, "The expanse did not open"))
                .thenExecute(() -> {
                    BossArena arena = BossArenas.at(player);
                    helper.assertTrue(arena.kind() == PromiseKind.SWITCHMAN && inside(player).chapter() == 2, "Wrong expanse");
                    helper.assertTrue(ExpanseDimension.isInside(arena.center(), player.position()), "The player is outside");
                    helper.assertFalse(player.isInWall(), "The player is stuck in a block");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(inside(player) != null, "The fight ended by itself");
                    inside(player).discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(player.level() == helper.getLevel() && player.position().distanceTo(home) < 2, "The player did not return"))
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 260, batch = "boss15")
    public static void silentExpanseTakesFightersAndReturnsThem(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.SILENT, player);
        Vec3 home = player.position();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null, "The expanse did not open"))
                .thenExecute(() -> {
                    BossArena arena = BossArenas.at(player);
                    helper.assertTrue(arena.kind() == PromiseKind.SILENT && inside(player).chapter() == 2, "Wrong expanse");
                    helper.assertTrue(ExpanseDimension.isInside(arena.center(), player.position()), "The player is outside");
                    helper.assertFalse(player.isInWall(), "The player is stuck in a block");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(inside(player) != null, "The fight ended by itself");
                    inside(player).discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(player.level() == helper.getLevel() && player.position().distanceTo(home) < 2, "The player did not return"))
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 400, batch = "boss16")
    public static void victoryGivesShardAndEntry(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.CLASSROOM, player);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null && !inside(player).isGathering(), "The expanse did not open"))
                .thenExecute(() -> inside(player).finishChapter())
                .thenWaitUntil(() -> helper.assertTrue(inside(player).chapter() == 3 && !inside(player).isGathering(), "No third chapter"))
                .thenExecute(() -> inside(player).hurt(player.damageSources().playerAttack(player), 9000))
                .thenWaitUntil(() -> helper.assertTrue(player.level() == helper.getLevel(), "The player did not return"))
                .thenExecute(() -> {
                    helper.assertTrue(WardenData.get(player).bestiary().fulfilled(PromiseKind.CLASSROOM) == 1, "No codex entry");
                    helper.assertTrue(player.getInventory().items.stream().anyMatch(stack -> stack.getItem() instanceof ShardItem), "No shard");
                })
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 260, batch = "boss17")
    public static void ownExpansePausesTheRules(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.SWITCHMAN, player);
        int[] age = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null && !inside(player).isGathering(), "The expanse did not open"))
                .thenExecute(() -> {
                    WardenData.get(player).setEnergy(WardenData.get(player).maxEnergy());
                    ExpanseManager.open(player);
                    age[0] = BossArenas.at(player).age();
                    helper.assertTrue(inside(player).isStunned(), "The boss was not staggered");
                    helper.assertTrue(WardenData.get(player).burnout() > 0, "Answering should cost burnout");
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertTrue(BossArenas.at(player).age() == age[0], "The rules kept running");
                    finish(helper, player);
                });
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "boss18")
    public static void leverSendsTheTrainIntoTheBoss(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.SWITCHMAN, player);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null && !inside(player).isGathering() && BossArenas.at(player).data() != 0
                        && BossArenas.at(player).age() % SwitchmanEntity.TIMETABLE < 10, "No train was announced"))
                .thenExecute(() -> {
                    BossArena arena = BossArenas.at(player);
                    BlockPos lever = at(arena, StationTerrain.lever(4, 1));
                    helper.assertTrue(arena.level().getBlockState(lever).is(Blocks.LEVER), "There is no lever");
                    helper.assertTrue(BossArenas.use(arena, player, lever) && arena.data() == 1 << 4, "The switch did not move the train");
                    inside(player).goalSelector.removeAllGoals(goal -> true);
                    inside(player).setPos(arena.centerVec().add(0, 1, SwitchmanEntity.TRACKS[4]));
                })
                .thenWaitUntil(() -> helper.assertTrue(inside(player).isStunned(), "The train missed the boss"))
                .thenExecute(() -> finish(helper, player));
    }

    @GameTest(template = "arena", timeoutTicks = 700, batch = "boss19")
    public static void rightTentRevealsTheFair(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.FAIR, player);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null && inside(player).sign() == 3, "The game did not start"))
                .thenExecute(() -> {
                    GreatPromise fair = inside(player);
                    List<FairTentEntity> tents = fair.level().getEntitiesOfClass(FairTentEntity.class, fair.getBoundingBox().inflate(30));
                    helper.assertTrue(tents.size() == 3, "Tents: " + tents.size());
                    FairTentEntity wrong = tents.stream().filter(tent -> tent.distanceTo(fair) > 2).findFirst().orElseThrow();
                    FairTentEntity right = tents.stream().filter(tent -> tent.distanceTo(fair) < 1).findFirst().orElseThrow();
                    player.attack(wrong);
                    helper.assertTrue(wrong.isRemoved() && fair.sign() == 3, "The wrong tent should burst");
                    player.attack(right);
                    helper.assertTrue(fair.isStunned() && fair.sign() == 0, "The Fair was not found");
                    finish(helper, player);
                });
    }

    @GameTest(template = "arena", timeoutTicks = 1200, batch = "boss20")
    public static void taskPunishesOnlyWhoFails(GameTestHelper helper) {
        ClassroomEntity boss = (ClassroomEntity) boss(helper, PromiseKind.CLASSROOM, 7.5, 4.5);
        ServerPlayer player = warden(helper, 7.5, 9.5);
        // Клас питає всіх на сорок блоків довкола, тож учасники попередніх перевірок не мають лишатися поруч.
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, boss.getBoundingBox().inflate(64), each -> each != boss && each != player).forEach(Entity::discard);
        player.setShiftKeyDown(true);
        boss.setTarget(player);
        boolean[] asked = new boolean[1];
        helper.onEachTick(() -> {
            // Навприсядки біля самої дошки, без ударів: усі завдання першого розділу виконано.
            player.moveTo(boss.getX(), boss.getY(), boss.getZ() + 4);
            asked[0] |= boss.isAsking();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(asked[0], "No task was given");
            helper.assertTrue(boss.isStunned(), "Recess did not start");
            player.discard();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "boss21")
    public static void bellsUnlockTheSilentOne(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 11.5);
        duel(helper, PromiseKind.SILENT, player);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(inside(player) != null && inside(player).sign() == 2, "The bells did not play"))
                .thenExecute(() -> {
                    BossArena arena = BossArenas.at(player);
                    SilentEntity boss = (SilentEntity) inside(player);
                    float health = boss.getHealth();
                    boss.hurt(boss.damageSources().generic(), 20);
                    float lockedLoss = health - boss.getHealth();
                    for (int bell : boss.melody()) {
                        BlockPos pos = BlockPos.containing(SilentEntity.bell(arena, bell).add(0, 1, 0));
                        helper.assertTrue(arena.level().getBlockState(pos).is(Blocks.BELL), "There is no bell at " + pos);
                        BossArenas.use(arena, player, pos);
                    }
                    helper.assertTrue(boss.isStunned() && !boss.isLocked(), "The melody did not open the lock");
                    boss.invulnerableTime = 0;
                    health = boss.getHealth();
                    boss.hurt(boss.damageSources().generic(), 20);
                    helper.assertTrue(health - boss.getHealth() > lockedLoss * 3, "The lock makes no difference");
                    finish(helper, player);
                });
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "boss22")
    public static void reminderCallsBossOnlyAtNight(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 1.5);
        ServerLevel level = helper.getLevel();
        long before = level.getDayTime();
        BlockPos bell = helper.absolutePos(new BlockPos(7, FLOOR, 5));
        level.setDayTime(6000);
        level.updateSkyBrightness();
        ReminderItem reminder = ModItems.REMINDERS.get(PromiseKind.FIELD_WATCH).get();
        helper.assertTrue(reminder.remind(player, bell) != null, "It answered by day");
        level.setDayTime(18000);
        level.updateSkyBrightness();
        Component refusal = reminder.remind(player, bell);
        level.setDayTime(before);
        level.updateSkyBrightness();
        List<GreatPromise> called = level.getEntitiesOfClass(GreatPromise.class, new AABB(bell).inflate(20));
        called.forEach(Entity::discard);
        player.discard();
        helper.assertTrue(refusal == null && called.size() == 1, "Night call failed: " + refusal + " " + called.size());
        helper.succeed();
    }
}
