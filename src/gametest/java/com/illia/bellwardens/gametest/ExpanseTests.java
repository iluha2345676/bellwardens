package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.construct.MailboxEntity;
import com.illia.bellwardens.entity.expanse.AddressedLetterEntity;
import com.illia.bellwardens.entity.expanse.LightRayEntity;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.illia.bellwardens.entity.expanse.SortingBoxEntity;
import com.illia.bellwardens.entity.expanse.WindowEntity;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseClash;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.expanse.ReturnPoint;
import com.illia.bellwardens.expanse.SmallCircle;
import com.illia.bellwardens.registry.ModAttachments;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.clay.WheelRhythm;
import com.illia.bellwardens.technique.clock.DialRhythm;
import com.illia.bellwardens.technique.glass.WindowRhythm;
import com.illia.bellwardens.technique.hive.CombRhythm;
import com.illia.bellwardens.technique.knot.LoomRhythm;
import com.illia.bellwardens.technique.post.PostRhythm;
import com.illia.bellwardens.technique.rime.LanternRhythm;
import com.illia.bellwardens.technique.rust.Scrap;
import com.illia.bellwardens.technique.rust.YardRhythm;
import com.illia.bellwardens.technique.tide.SeaMemory;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки обширів. Кожна має власну групу, бо купол захопив би істот із сусідніх майданчиків. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExpanseTests {
    private static final int FLOOR = 2;
    private static final int OPENED = Expanse.UNFOLD_TICKS + 3;

    private ExpanseTests() {}

    private static ServerPlayer warden(GameTestHelper helper, double x, double z) {
        return warden(helper, x, z, Attunement.TIDE);
    }

    private static ServerPlayer warden(GameTestHelper helper, double x, double z, Attunement attunement) {
        ServerPlayer player = CoreTests.player(helper);
        helper.getLevel().getServer().setPvpAllowed(true);
        Vec3 spot = helper.absoluteVec(new Vec3(x, FLOOR, z));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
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
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        husk.setHealth(500);
        return husk;
    }

    /** Після переходу між вимірами істота стає новим об'єктом із тим самим UUID. Її поведінка вмикається знову, тож прибираємо її ще раз. */
    private static LivingEntity inside(GameTestHelper helper, Entity entity) {
        LivingEntity found = (LivingEntity) ExpanseDimension.level(helper.getLevel().getServer()).getEntity(entity.getUUID());
        if (found instanceof Mob mob) {
            mob.targetSelector.removeAllGoals(goal -> true);
            mob.goalSelector.removeAllGoals(goal -> true);
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        return found;
    }

    /** Справжній клієнт підтверджує перехід сам. Доти гра робить гравця невразливим. */
    private static void arrive(ServerPlayer player) {
        player.hasChangedDimension();
    }

    @GameTest(template = "arena", batch = "expanse_travel", timeoutTicks = 200)
    public static void everyoneTravelsThereAndBack(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5);
        Vec3 home = owner.position();
        Husk husk = target(helper, 10.5, 8.5);
        Vec3 huskHome = husk.position();
        Entity cow = helper.spawn(EntityType.COW, new Vec3(5.5, FLOOR, 5.5));
        Expanse expanse = ExpanseManager.open(owner);
        helper.assertTrue(expanse != null, "expanse must open");
        helper.runAtTickTime(OPENED, () -> {
            helper.assertTrue(ExpanseDimension.is(owner.level()), "owner must be inside");
            helper.assertTrue(inside(helper, husk) != null, "foe must be inside");
            helper.assertTrue(cow.isAlive() && cow.level() == helper.getLevel(), "cow must stay");
            helper.assertTrue(ExpanseDimension.isInside(expanse.center(), owner.position()), "owner position");
            helper.assertTrue(expanse.level().getBlockState(owner.blockPosition()).getCollisionShape(expanse.level(), owner.blockPosition()).isEmpty(),
                    "owner must not be stuck in a block");
            helper.assertTrue(expanse.level().getBlockState(expanse.center().offset(11, 8, -7)).is(Blocks.CHAIN), "ship chain");
            expanse.close();
        });
        helper.runAtTickTime(OPENED + 5, () -> {
            helper.assertTrue(owner.level() == helper.getLevel(), "owner must be back");
            helper.assertTrue(owner.position().distanceTo(home) < 0.1, "owner home");
            Entity back = helper.getLevel().getEntity(husk.getUUID());
            helper.assertTrue(back != null && back.position().distanceTo(huskHome) < 1, "foe home");
            helper.assertFalse(back.hasData(ModAttachments.RETURN_POINT), "return point must be cleared");
            WardenData data = WardenData.get(owner);
            helper.assertTrue(data.burnout() > 1000, "burnout " + data.burnout());
            helper.assertFalse(AbilityExecutor.tryCast(owner, 0), "no abilities during burnout");
            helper.assertFalse(ExpanseManager.beginGesture(owner), "no expanse during burnout");
            data.clearCooldowns();
            helper.assertTrue(AbilityExecutor.tryCast(owner, 0), "abilities return after burnout");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_sea", timeoutTicks = 320)
    public static void seaLiftsAndStrikesButChainHolds(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5);
        Husk free = target(helper, 12.5, 12.5);
        Husk holder = target(helper, 4.5, 12.5);
        Expanse expanse = ExpanseManager.open(owner);
        double[] top = {0, 0};
        helper.onEachTick(() -> {
            if (helper.getTick() == OPENED) {
                // Другого ворога ставимо просто біля якірного ланцюга.
                Vec3 chain = expanse.centerVec().add(11, 3, -6);
                Mob mob = (Mob) inside(helper, holder);
                mob.teleportTo(chain.x, chain.y, chain.z);
            }
            if (helper.getTick() > OPENED && !expanse.isClosed() && SeaMemory.isFlooded(expanse.age())) {
                top[0] = Math.max(top[0], inside(helper, free).getY());
                top[1] = Math.max(top[1], inside(helper, holder).getY());
                if (SeaMemory.phase(expanse.age()) < SeaMemory.PERIOD - 2) {
                    helper.assertValueEqual(inside(helper, free).getHealth(), 500f, "no damage before the ebb");
                }
            }
        });
        helper.runAtTickTime(OPENED + SeaMemory.PERIOD + 8, () -> {
            helper.assertTrue(top[0] > ExpanseDimension.FLOOR + 5, "free foe must rise, top " + top[0]);
            helper.assertTrue(top[1] < ExpanseDimension.FLOOR + 5, "foe at the chain must stay, top " + top[1]);
            helper.assertTrue(inside(helper, free).getHealth() < 500, "sure hit on the free foe");
            helper.assertTrue(inside(helper, holder).getHealth() < 500, "sure hit on the foe at the chain");
            helper.assertValueEqual(owner.getHealth(), owner.getMaxHealth(), "owner health");
            expanse.close();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_defence", timeoutTicks = 420)
    public static void circleSheltersAndCounterwaveBreaks(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5);
        ServerPlayer guest = warden(helper, 8.5, 12.5);
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED + 90, () -> {
            helper.assertTrue(ExpanseDimension.is(guest.level()), "guest must be inside");
            arrive(owner);
            arrive(guest);
            SmallCircle.press(guest);
            helper.assertTrue(SmallCircleEntity.isSheltered(guest), "circle must shelter its owner");
            helper.assertFalse(SmallCircleEntity.isSheltered(owner), "circle must not shelter a foe");
        });
        boolean[] countered = {false};
        helper.onEachTick(() -> {
            if (!countered[0] && helper.getTick() > OPENED + 91 && SeaMemory.ticksToEbb(expanse.age()) <= 8) {
                countered[0] = true;
                SmallCircle.press(guest);
                helper.assertValueEqual(expanse.strength(), 75f, "counterwave must weaken the boundary");
                helper.assertTrue(owner.getHealth() < owner.getMaxHealth(), "counterwave must hurt the owner");
                helper.assertTrue(SmallCircleEntity.of(guest) != null, "circle must survive the counterwave");
            }
        });
        helper.runAtTickTime(OPENED + SeaMemory.PERIOD + 6, () -> {
            helper.assertTrue(countered[0], "counterwave must happen");
            helper.assertValueEqual(guest.getHealth(), guest.getMaxHealth(), "sheltered guest health");
            helper.assertFalse(guest.hasEffect(MobEffects.LEVITATION), "sheltered guest must not float");
            // Удари ззовні добивають межу.
            expanse.shell().hurt(helper.getLevel().damageSources().generic(), 80);
        });
        helper.runAtTickTime(OPENED + SeaMemory.PERIOD + 12, () -> {
            helper.assertTrue(expanse.isClosed(), "broken boundary must close the expanse");
            helper.assertTrue(guest.level() == helper.getLevel(), "guest must be back");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_clash", timeoutTicks = 700)
    public static void strongerRivalTakesTheExpanse(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5);
        ServerPlayer rival = warden(helper, 8.5, 12.5);
        WardenData strong = WardenData.get(rival);
        strong.setLevel(60);
        strong.setEnergy(strong.maxEnergy());
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED, () -> {
            helper.assertTrue(ExpanseManager.open(rival) == expanse, "answer must target the same expanse");
            helper.assertTrue(expanse.clash() != null, "clash must start");
            int frozen = expanse.age();
            helper.runAfterDelay(20, () -> helper.assertValueEqual(expanse.age(), frozen, "rules must pause during a clash"));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > OPENED + 21 && expanse.clash() == null, "clash is still going");
            helper.assertTrue(expanse.isOwner(rival), "rival must own the expanse");
            helper.assertTrue(WardenData.get(owner).burnout() > 0, "loser must burn out");
            helper.assertFalse(expanse.isClosed(), "expanse goes on");
            expanse.close();
        });
    }

    @GameTest(template = "arena", batch = "expanse_echo", timeoutTicks = 700)
    public static void hitsDecideClashWithEcho(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5);
        Husk husk = target(helper, 8.5, 11.5);
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED, () -> {
            expanse.startClash(ExpanseClash.Rival.echo(12, Attunement.TIDE));
            float before = expanse.clash().balance();
            LivingEntity foe = inside(helper, husk);
            foe.hurt(expanse.level().damageSources().playerAttack(owner), 10);
            helper.assertTrue(expanse.clash().balance() > before + 0.05f, "a hit must shift the balance");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > OPENED + 1 && expanse.clash() == null, "clash is still going");
            helper.assertFalse(expanse.isClosed(), "owner must win");
            expanse.close();
        });
    }

    @GameTest(template = "arena", batch = "expanse_death", timeoutTicks = 200)
    public static void ownerDeathReleasesEveryone(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5);
        ServerPlayer guest = warden(helper, 8.5, 12.5);
        Vec3 home = guest.position();
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED, () -> {
            arrive(owner);
            owner.kill();
        });
        helper.runAtTickTime(OPENED + 5, () -> {
            helper.assertTrue(expanse.isClosed(), "expanse must close");
            helper.assertTrue(guest.level() == helper.getLevel() && guest.position().distanceTo(home) < 0.1, "guest must be home");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_logout", timeoutTicks = 200)
    public static void leavingTheGameIsSafe(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5);
        ServerPlayer guest = warden(helper, 8.5, 12.5);
        Vec3 ownerHome = owner.position();
        Vec3 home = guest.position();
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED, () -> {
            helper.getLevel().getServer().getPlayerList().remove(owner);
            helper.assertTrue(expanse.isClosed(), "expanse must close with its owner");
            helper.assertTrue(owner.level() == helper.getLevel() && owner.position().distanceTo(ownerHome) < 0.1, "owner must be saved at home");
            helper.assertTrue(WardenData.get(owner).burnout() > 0, "logout must not cancel burnout");
            helper.assertTrue(guest.level() == helper.getLevel(), "guest must be home");
        });
        helper.runAtTickTime(OPENED + 5, () -> {
            // Так виглядає гість, який вийшов у бою й повернувся, коли обширу вже немає.
            guest.setData(ModAttachments.RETURN_POINT, ReturnPoint.of(guest));
            guest.changeDimension(new DimensionTransition(expanse.level(), expanse.centerVec().add(0, 4, 0), Vec3.ZERO, 0, 0,
                    DimensionTransition.DO_NOTHING));
        });
        helper.runAtTickTime(OPENED + 10, () -> {
            helper.assertTrue(guest.level() == helper.getLevel() && guest.position().distanceTo(home) < 1, "stray guest must return home");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_gesture", timeoutTicks = 200)
    public static void gestureNeedsLevelAndFullHold(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        WardenData data = WardenData.get(player);
        data.setLevel(5);
        helper.assertFalse(ExpanseManager.beginGesture(player), "level 5 is too low");
        data.setLevel(20);
        data.setEnergy(data.maxEnergy());
        helper.assertTrue(ExpanseManager.beginGesture(player), "gesture must start");
        helper.assertFalse(AbilityExecutor.tryCast(player, 0), "no abilities during the gesture");
        helper.runAtTickTime(20, () -> ExpanseManager.cancelGesture(player));
        helper.runAtTickTime(60, () -> {
            helper.assertValueEqual(data.energy(), data.maxEnergy(), "cancelled gesture is free");
            helper.assertTrue(ExpanseManager.beginGesture(player), "gesture must start again");
        });
        helper.runAtTickTime(60 + 42 + OPENED, () -> {
            helper.assertTrue(ExpanseDimension.is(player.level()), "full hold must open the expanse");
            ExpanseManager.at(player).close();
            helper.succeed();
        });
    }

    private static <T extends Entity> List<T> within(Expanse expanse, Class<T> type) {
        return expanse.level().getEntitiesOfClass(type, ExpanseDimension.bounds(expanse.center()));
    }

    @GameTest(template = "arena", batch = "expanse_windows", timeoutTicks = 400)
    public static void rayStrikesItsPathAndBrokenWindowStopsIt(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.GLASS);
        Husk husk = target(helper, 11.5, 8.5);
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED + WindowRhythm.AIM + 5, () -> {
            helper.assertValueEqual(within(expanse, WindowEntity.class).size(), 16, "windows");
            LightRayEntity ray = within(expanse, LightRayEntity.class).getFirst();
            LivingEntity foe = inside(helper, husk);
            Vec3 middle = ray.position().add(ray.points().get(0).add(ray.points().get(1)).scale(0.5));
            foe.teleportTo(middle.x, middle.y, middle.z);
        });
        helper.runAtTickTime(OPENED + WindowRhythm.PERIOD + 4, () -> {
            helper.assertTrue(inside(helper, husk).getHealth() < 500, "ray must strike the foe on its path");
            helper.assertValueEqual(owner.getHealth(), owner.getMaxHealth(), "owner health");
            inside(helper, husk).setHealth(500);
        });
        helper.runAtTickTime(OPENED + WindowRhythm.PERIOD + WindowRhythm.AIM + 5, () -> {
            LivingEntity foe = inside(helper, husk);
            for (WindowEntity window : within(expanse, WindowEntity.class)) {
                window.hurt(expanse.level().damageSources().mobAttack(foe), 20);
                helper.assertTrue(window.isBroken(), "a guest must be able to break a window");
            }
        });
        helper.runAtTickTime(OPENED + 2 * WindowRhythm.PERIOD + 4, () -> {
            helper.assertTrue(within(expanse, LightRayEntity.class).isEmpty(), "no windows, no ray");
            helper.assertValueEqual(inside(helper, husk).getHealth(), 500f, "broken windows must stop the ray");
            expanse.close();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_workshop", timeoutTicks = 400)
    public static void wheelCarriesAndKilnBakes(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.CLAY);
        Husk outer = target(helper, 8.5, 1.5);
        Husk calm = target(helper, 9.5, 9.5);
        Expanse expanse = ExpanseManager.open(owner);
        Vec3[] start = new Vec3[2];
        helper.runAtTickTime(OPENED, () -> {
            inside(helper, outer);
            inside(helper, calm);
        });
        helper.runAtTickTime(OPENED + WheelRhythm.SPIN, () -> {
            start[0] = inside(helper, outer).position();
            start[1] = inside(helper, calm).position();
        });
        helper.runAtTickTime(OPENED + WheelRhythm.HEAT + 20, () -> {
            helper.assertTrue(inside(helper, outer).position().distanceTo(start[0]) > 3, "wheel must carry the foe");
            helper.assertTrue(inside(helper, calm).position().distanceTo(start[1]) < 1, "the middle must be calm");
            helper.assertTrue(inside(helper, outer).hasEffect(ModEffects.CLAYED), "clay must stick to the carried foe");
            helper.assertFalse(inside(helper, calm).hasEffect(ModEffects.CLAYED), "no clay in the middle");
        });
        helper.runAtTickTime(OPENED + WheelRhythm.PERIOD + 6, () -> {
            helper.assertTrue(inside(helper, outer).getHealth() < 500 && inside(helper, calm).getHealth() < 500, "kiln reaches everyone");
            helper.assertTrue(inside(helper, outer).hasEffect(ModEffects.BAKED), "wet clay must bake");
            expanse.close();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_loom", timeoutTicks = 300)
    public static void loomSparesTheLiftedStripe(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.KNOT);
        Husk first = target(helper, 11.5, 8.5);
        Husk second = target(helper, 11.5, 10.5);
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED + LoomRhythm.LIFT, () -> {
            // Сусідні смуги завжди різного кольору.
            Vec3 center = expanse.centerVec();
            inside(helper, first).teleportTo(center.x + 5, center.y + 1, center.z);
            inside(helper, second).teleportTo(center.x + 5, center.y + 1, center.z + LoomRhythm.STRIP);
        });
        helper.runAtTickTime(OPENED + LoomRhythm.PERIOD + 4, () -> {
            boolean firstHit = inside(helper, first).getHealth() < 500;
            boolean secondHit = inside(helper, second).getHealth() < 500;
            helper.assertTrue(firstHit != secondHit, "exactly one stripe is struck: " + firstHit + ", " + secondHit);
            helper.assertTrue(inside(helper, firstHit ? first : second).hasEffect(ModEffects.TANGLED), "beater must tangle");
            helper.assertValueEqual(firstHit ? 1 : 0, LoomRhythm.lifted(1), "stripe with the shown colour is safe");
            expanse.close();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_post", timeoutTicks = 600)
    public static void letterReachesGuestUnlessBoxed(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.POST);
        Husk husk = target(helper, 11.5, 8.5);
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED + PostRhythm.DISPATCH - 5, () -> {
            helper.assertValueEqual(within(expanse, SortingBoxEntity.class).size(), 8, "boxes");
            SortingBoxEntity box = within(expanse, SortingBoxEntity.class).getFirst();
            inside(helper, husk).teleportTo(box.getX(), box.getY(), box.getZ());
        });
        helper.runAtTickTime(OPENED + PostRhythm.DISPATCH + 5, () ->
                helper.assertValueEqual(within(expanse, AddressedLetterEntity.class).size(), 1, "one letter for one guest"));
        helper.runAtTickTime(OPENED + PostRhythm.PERIOD + 4, () -> {
            helper.assertTrue(within(expanse, AddressedLetterEntity.class).isEmpty(), "letter must end its journey");
            helper.assertValueEqual(inside(helper, husk).getHealth(), 500f, "open box must swallow the letter");
            helper.assertValueEqual(within(expanse, SortingBoxEntity.class).stream().filter(MailboxEntity::isFull).count(), 1L, "shut boxes");
            // У другому колі жодна скринька вже не прийме листа.
            within(expanse, SortingBoxEntity.class).forEach(SortingBoxEntity::swallow);
        });
        helper.runAtTickTime(OPENED + 2 * PostRhythm.PERIOD + 4, () -> {
            helper.assertTrue(inside(helper, husk).getHealth() < 500, "letter must reach the guest");
            expanse.close();
            helper.succeed();
        });
    }

    /** Точка на циферблаті: година від 0 до 12 і відстань від середини. */
    private static void standAt(Expanse expanse, LivingEntity entity, double hour, double radius) {
        double angle = hour * Math.PI / 6;
        Vec3 center = expanse.centerVec();
        entity.teleportTo(center.x + Math.sin(angle) * radius, center.y + 1, center.z - Math.cos(angle) * radius);
    }

    @GameTest(template = "arena", batch = "expanse_dial", timeoutTicks = 300)
    public static void handsLeaveSafeWedges(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.CLOCK);
        List<Husk> husks = List.of(target(helper, 11.5, 8.5), target(helper, 5.5, 8.5), target(helper, 8.5, 11.5), target(helper, 8.5, 5.5));
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED + DialRhythm.WARN, () -> {
            double swept = DialRhythm.hour(0) + DialRhythm.arc(0) / 2.0;
            // Довга стрілка пройде зовні через цей клин, а коротка всередині обійде решту кола.
            standAt(expanse, inside(helper, husks.get(0)), swept, 17);
            standAt(expanse, inside(helper, husks.get(1)), swept, 6);
            standAt(expanse, inside(helper, husks.get(2)), swept + 6, 17);
            standAt(expanse, inside(helper, husks.get(3)), swept + 6, 6);
        });
        helper.runAtTickTime(OPENED + DialRhythm.PERIOD + DialRhythm.SWEEP + 4, () -> {
            helper.assertTrue(inside(helper, husks.get(0)).getHealth() < 500, "long hand must strike outside");
            helper.assertValueEqual(inside(helper, husks.get(1)).getHealth(), 500f, "inner wedge is safe");
            helper.assertValueEqual(inside(helper, husks.get(2)).getHealth(), 500f, "outer wedge is safe");
            helper.assertTrue(inside(helper, husks.get(3)).getHealth() < 500, "short hand must strike inside");
            expanse.close();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_comb", timeoutTicks = 300)
    public static void swarmStrikesOnlyMarkedCells(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.HIVE);
        Husk marked = target(helper, 11.5, 8.5);
        Husk free = target(helper, 5.5, 8.5);
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED + CombRhythm.WARN, () -> {
            Vec3 center = expanse.centerVec();
            int hot = 1;
            int cold = 1;
            while (!CombRhythm.isSwarmed(0, hot)) {
                hot++;
            }
            while (CombRhythm.isSwarmed(0, cold)) {
                cold++;
            }
            inside(helper, marked).teleportTo(center.x + CombRhythm.x(hot), center.y + 1, center.z + CombRhythm.z(hot));
            inside(helper, free).teleportTo(center.x + CombRhythm.x(cold), center.y + 1, center.z + CombRhythm.z(cold));
        });
        helper.runAtTickTime(OPENED + CombRhythm.PERIOD + 4, () -> {
            helper.assertTrue(inside(helper, marked).getHealth() < 500, "marked cell must be struck");
            helper.assertValueEqual(inside(helper, free).getHealth(), 500f, "other cells are safe");
            for (int beat = 0; beat < 12; beat++) {
                for (int cell = 0; cell < CombRhythm.CELLS; cell++) {
                    helper.assertFalse(CombRhythm.isSwarmed(beat, cell) && CombRhythm.isSwarmed(beat + 1, cell), "a cell just left must stay safe");
                }
            }
            expanse.close();
            helper.succeed();
        });
    }

    private static void place(Expanse expanse, LivingEntity entity, double x, double z) {
        Vec3 center = expanse.centerVec();
        entity.teleportTo(center.x + x, center.y + 1, center.z + z);
    }

    @GameTest(template = "arena", batch = "expanse_night", timeoutTicks = 300)
    public static void onlyLitLanternsKeepNightAway(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.RIME);
        List<Husk> husks = List.of(target(helper, 11.5, 8.5), target(helper, 5.5, 8.5), target(helper, 8.5, 11.5));
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED + LanternRhythm.WARN, () -> {
            // У першу хвилю горять нульовий і другий ліхтарі.
            place(expanse, inside(helper, husks.get(0)), LanternRhythm.x(0) + 2, LanternRhythm.z(0));
            place(expanse, inside(helper, husks.get(1)), LanternRhythm.x(1) + 2, LanternRhythm.z(1));
            place(expanse, inside(helper, husks.get(2)), 0, 0);
        });
        helper.runAtTickTime(OPENED + LanternRhythm.PERIOD + 4, () -> {
            helper.assertValueEqual(inside(helper, husks.get(0)).getHealth(), 500f, "lit lantern keeps warm");
            helper.assertTrue(inside(helper, husks.get(1)).getHealth() < 500, "dead lantern does not help");
            helper.assertTrue(inside(helper, husks.get(2)).getHealth() < 500, "open ice is cold");
            expanse.close();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", batch = "expanse_yard", timeoutTicks = 460)
    public static void machinesStrikeBySchedule(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.RUST);
        List<Husk> husks = List.of(target(helper, 11.5, 8.5), target(helper, 5.5, 8.5));
        Expanse expanse = ExpanseManager.open(owner);
        // Спершу преси: б'ють середню плиту, а сусідню минають. Тоді кран: коло небезпечне, середина ні. Тоді подрібнювач на сході.
        double[][] spots = {{0, 0, 8, 0}, {12, 0, 0, 0}, {14, 0, -14, 0}};
        for (int beat = 0; beat < 3; beat++) {
            int now = beat;
            float[] before = new float[2];
            helper.runAtTickTime(OPENED + YardRhythm.PERIOD * (beat + 1) - 14, () -> {
                place(expanse, inside(helper, husks.get(0)), spots[now][0], spots[now][1]);
                place(expanse, inside(helper, husks.get(1)), spots[now][2], spots[now][3]);
                before[0] = inside(helper, husks.get(0)).getHealth();
                before[1] = inside(helper, husks.get(1)).getHealth();
            });
            helper.runAtTickTime(OPENED + YardRhythm.PERIOD * (beat + 1) + 4, () -> {
                helper.assertTrue(inside(helper, husks.get(0)).getHealth() < before[0], YardRhythm.machine(now) + " must strike");
                helper.assertValueEqual(inside(helper, husks.get(1)).getHealth(), before[1], YardRhythm.machine(now) + " must miss");
                if (now == 2) {
                    helper.assertValueEqual(Scrap.count(owner), 3, "every machine leaves scrap");
                    expanse.close();
                    helper.succeed();
                }
            });
        }
    }

    @GameTest(template = "arena", batch = "expanse_takeover", timeoutTicks = 700)
    public static void winnerBringsItsOwnPlace(GameTestHelper helper) {
        ServerPlayer owner = warden(helper, 8.5, 8.5, Attunement.GLASS);
        ServerPlayer rival = warden(helper, 8.5, 12.5, Attunement.CLAY);
        WardenData strong = WardenData.get(rival);
        strong.setLevel(60);
        strong.setEnergy(strong.maxEnergy());
        Expanse expanse = ExpanseManager.open(owner);
        helper.runAtTickTime(OPENED, () -> {
            helper.assertTrue(ExpanseManager.open(rival) == expanse, "answer must target the same expanse");
            helper.assertTrue(expanse.level().getBlockState(expanse.center()).is(Blocks.ORANGE_STAINED_GLASS), "window hall floor");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > OPENED + 1 && expanse.isOwner(rival), "clash is still going");
            helper.assertValueEqual(expanse.type().attunement(), Attunement.CLAY, "type of the winner");
            helper.assertTrue(expanse.level().getBlockState(expanse.center()).is(Blocks.CLAY), "workshop floor");
            helper.assertTrue(within(expanse, WindowEntity.class).isEmpty(), "windows must be gone");
            for (ServerPlayer player : List.of(owner, rival)) {
                helper.assertTrue(expanse.level().noCollision(player), "nobody may be stuck in the new place");
            }
            expanse.close();
        });
    }
}
