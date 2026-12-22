package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.construct.CapsuleEntity;
import com.illia.bellwardens.entity.construct.MailboxEntity;
import com.illia.bellwardens.entity.projectile.ParcelEntity;
import com.illia.bellwardens.entity.projectile.SwingRopeEntity;
import com.illia.bellwardens.entity.projectile.TripLineEntity;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.knot.Tangle;
import com.illia.bellwardens.technique.knot.Tension;
import com.illia.bellwardens.technique.post.Stamps;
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

/** Автоматичні перевірки Вузлярського й Поштового ладів. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KnotPostTests {
    private static final int FLOOR = 2;

    private KnotPostTests() {}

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
    public static void knotAndPostAreComplete(GameTestHelper helper) {
        for (Attunement attunement : List.of(Attunement.KNOT, Attunement.POST)) {
            helper.assertTrue(attunement.isAvailable(), attunement + " must be available");
            helper.assertValueEqual(ModAbilities.of(attunement).size(), 5, attunement + " abilities");
            for (Ability ability : ModAbilities.of(attunement)) {
                helper.assertTrue(ability.stats().cost() > 0 && ability.stats().cooldown() > 0, "stats of " + ability.id());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void lassoDragsFoe(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.KNOT);
        Husk husk = target(helper, 8.5, 8.5);
        cast(helper, player, ModAbilities.LASSO.get());
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(husk.getHealth() < 200 && Tangle.loops(husk) == 1, "noose must catch");
            helper.assertValueEqual(Tension.ropes(player), 1, "taut ropes");
            Vec3 away = helper.absoluteVec(new Vec3(1.5, FLOOR, 1.5));
            player.teleportTo(away.x, away.y, away.z);
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(husk.distanceTo(player) < 6, "foe must follow, distance " + husk.distanceTo(player));
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void tripLineTripsOncePerPass(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.KNOT);
        player.setXRot(12);
        cast(helper, player, ModAbilities.TRIP_LINE.get());
        Husk husk = target(helper, 5.5, 8.5);
        helper.runAtTickTime(5, () -> {
            helper.assertValueEqual(husk.getHealth(), 200f, "foe beside the line is safe");
            Vec3 on = helper.absoluteVec(new Vec3(8.5, FLOOR, 7));
            husk.teleportTo(on.x, on.y, on.z);
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(husk.getHealth() < 200 && husk.hasEffect(ModEffects.STAGGER), "foe must trip");
            helper.assertValueEqual(near(player, TripLineEntity.class).getFirst().plucked(), 1, "one fall");
            helper.succeed();
        });
    }

    /** Майданчик без стелі, бо невидимі бар'єри над ним теж є опорою для линви. */
    @GameTest(template = "arena", timeoutTicks = 100, skyAccess = true)
    public static void swingNeedsHoldAndLifts(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.KNOT);
        WardenData data = WardenData.get(player);
        player.setXRot(-90);
        cast(helper, player, ModAbilities.SWING.get());
        helper.assertTrue(near(player, SwingRopeEntity.class).isEmpty(), "nothing to hold in the sky");
        helper.assertValueEqual(data.energy(), data.maxEnergy(), "missed swing is free");
        helper.setBlock(new BlockPos(8, 8, 3), Blocks.STONE);
        cast(helper, player, ModAbilities.SWING.get());
        helper.assertValueEqual(near(player, SwingRopeEntity.class).size(), 1, "rope");
        helper.assertTrue(player.getDeltaMovement().y > 0.7, "swing must lift, speed " + player.getDeltaMovement().y);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 140)
    public static void netHoldsAndKnotGathers(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.KNOT);
        Husk left = target(helper, 7, 9.5);
        Husk right = target(helper, 10, 9.5);
        player.setXRot(10);
        cast(helper, player, ModAbilities.NET.get());
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(Tangle.loops(left) == 2 && Tangle.loops(right) == 2, "net must cover both foes");
            float before = left.getHealth();
            cast(helper, player, ModAbilities.CINCH.get());
            helper.runAfterDelay(18, () -> {
                helper.assertTrue(left.distanceTo(right) < 2.8, "foes must be together, distance " + left.distanceTo(right));
                helper.assertTrue(left.getHealth() < before - 8, "loops must hurt");
                helper.assertValueEqual(Tangle.loops(left), 0, "loops must be spent");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void lettersStampAndReturnToAddressee(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.POST);
        Husk husk = target(helper, 8.5, 9.5);
        cast(helper, player, ModAbilities.LETTERS.get());
        helper.runAtTickTime(30, () -> {
            float first = 200 - husk.getHealth();
            helper.assertTrue(first > 0 && Stamps.isStamped(husk), "letters must stamp");
            helper.assertValueEqual(Stamps.count(player), 1, "one stamp above the foe");
            // Тепер гравець дивиться повз, але листи знають адресу.
            player.setYRot(80);
            player.setYHeadRot(80);
            cast(helper, player, ModAbilities.LETTERS.get());
            helper.runAfterDelay(35, () -> {
                helper.assertTrue(200 - husk.getHealth() > first * 1.6f, "letters must find the marked foe");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void mailboxSendsAndTubeArrives(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.POST);
        player.setXRot(14);
        cast(helper, player, ModAbilities.MAILBOX.get());
        Husk husk = target(helper, 13.5, 13.5);
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(husk.getHealth() < 200, "mailbox must write on its own");
            MailboxEntity box = MailboxEntity.of(player);
            helper.assertTrue(box != null && box.distanceTo(player) > 4, "mailbox must stand ahead");
            cast(helper, player, ModAbilities.TUBE.get());
            helper.assertTrue(player.getVehicle() instanceof CapsuleEntity, "player must ride");
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(player.getVehicle() == null && player.distanceTo(box) < 2, "tube must lead to the mailbox");
                cast(helper, player, ModAbilities.MAILBOX.get());
                helper.assertTrue(box.isFolding(), "new mailbox replaces the old one");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void parcelGrowsHeavier(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.POST);
        player.setXRot(20);
        cast(helper, player, ModAbilities.PARCEL.get());
        Husk husk = target(helper, 2.5, 14.5);
        helper.runAtTickTime(100, () -> {
            ParcelEntity parcel = near(player, ParcelEntity.class).getFirst();
            helper.assertTrue(parcel.weight(0) > 0.9f, "weight " + parcel.weight(0));
            husk.teleportTo(parcel.getX() + 1, parcel.getY(), parcel.getZ());
        });
        helper.runAtTickTime(106, () -> {
            helper.assertTrue(husk.getHealth() < 188 && Stamps.isStamped(husk), "heavy parcel must hurt, health " + husk.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void forwardingMailsDamageBack(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.POST);
        Husk husk = target(helper, 8.5, 6.5);
        cast(helper, player, ModAbilities.FORWARDING.get());
        // Перші три секунди після входу гра не дає ранити гравця.
        Vec3 spot = player.position();
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.invulnerableTime = 0;
        player.hurt(helper.getLevel().damageSources().mobProjectile(husk, husk), 10);
        float lost = player.getMaxHealth() - player.getHealth();
        helper.assertTrue(lost > 5.5f && lost < 6.5f, "two fifths must be forwarded, lost " + lost);
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < 200, "letter must reach the attacker"));
    }
}
