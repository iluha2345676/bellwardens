package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityExecutor;
import com.illia.bellwardens.combat.Awareness;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.AttunementRitual;
import com.illia.bellwardens.technique.voiceless.Silence;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowBook;
import com.illia.bellwardens.vow.VowManager;
import com.illia.bellwardens.vow.VowTestAccess;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки обітниць, Порушеного слова й Безголосих. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VowTests {
    private static final int FLOOR = 2;

    private VowTests() {}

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

    private static BlockPos bell(GameTestHelper helper) {
        BlockPos spot = new BlockPos(10, FLOOR, 4);
        helper.setBlock(spot, Blocks.BELL);
        return helper.absolutePos(spot);
    }

    /** Рве всі пасма обітниці, не чекаючи перепочинку між ними. */
    private static void breakVow(ServerPlayer player, Vow vow) {
        VowBook book = WardenData.get(player).vows();
        for (int i = 0; i < VowBook.STRANDS; i++) {
            VowTestAccess.clearGrace(book, vow);
            VowManager.tear(player, vow);
        }
    }

    private static void strike(ServerPlayer player, Husk husk) {
        husk.invulnerableTime = 0;
        husk.hurt(player.damageSources().playerAttack(player), 10);
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void vowNeedsBellAndLimit(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        helper.assertFalse(VowManager.swear(player, Vow.LANTERN), "no bell, no vow");
        bell(helper);
        helper.assertTrue(VowManager.swear(player, Vow.LANTERN) && VowManager.swear(player, Vow.EYES), "two vows near a bell");
        helper.assertFalse(VowManager.swear(player, Vow.TREE), "novices hold two vows");
        WardenData.get(player).setEnergy(50);
        helper.assertTrue(VowManager.release(player, Vow.EYES), "vow may be returned");
        helper.assertValueEqual(WardenData.get(player).energy(), 25f, "bell takes half");
        helper.assertTrue(book.broken().isEmpty() && !VowManager.swear(player, Vow.EYES), "same vow must rest, no debt");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void boonsGrowAndNotchStays(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        VowManager.bind(player, Vow.HOME, bell);
        VowManager.bind(player, Vow.BREAD, bell);
        WardenData data = WardenData.get(player);
        helper.assertValueEqual(player.getMaxHealth(), 24f, "bread gives two hearts");
        float first = book.boon(Vow.HOME);
        VowManager.age(player, 1);
        helper.assertTrue(book.boon(Vow.HOME) > first && player.getMaxHealth() == 26, "second day gives more");
        VowManager.age(player, 2);
        helper.assertTrue(book.held().isEmpty() && book.notches(Vow.HOME) == 1 && book.notches() == 2, "kept vows leave notches");
        helper.assertValueEqual(player.getMaxHealth(), 20f, "boon ends with the vow");
        float marked = data.maxEnergy();
        data.setAttunement(Attunement.TIDE);
        helper.assertTrue(marked > 0 && VowManager.swear(player, Vow.HOME), "kept vow may be sworn again at once");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void eveningAsksForDailyVows(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        VowManager.bind(player, Vow.TREE, bell);
        VowManager.bind(player, Vow.HOME, bell);
        VowManager.dusk(player);
        helper.assertValueEqual(book.get(Vow.TREE).strands(), 3, "first evening is forgiven");
        VowTestAccess.age(book, Vow.TREE, 7000);
        VowTestAccess.age(book, Vow.HOME, 7000);
        VowManager.dusk(player);
        helper.assertValueEqual(book.get(Vow.TREE).strands(), 2, "no tree, a strand snaps");
        helper.assertValueEqual(book.get(Vow.HOME).strands(), 3, "player is home");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void actionsTearStrands(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        Husk husk = target(helper, 8.5, 6);
        husk.setYRot(0);
        husk.setYHeadRot(0);
        VowManager.bind(player, Vow.EYES, bell);
        VowManager.bind(player, Vow.PATIENCE, bell);
        strike(player, husk);
        helper.assertValueEqual(book.get(Vow.EYES).strands(), 2, "blow from behind");
        helper.assertValueEqual(book.get(Vow.PATIENCE).strands(), 2, "attacked first");
        strike(player, husk);
        helper.assertValueEqual(book.get(Vow.EYES).strands(), 2, "time to stop is given");
        husk.setYHeadRot(180);
        float before = husk.getHealth();
        strike(player, husk);
        helper.assertTrue(before - husk.getHealth() > 10 * 1.05f * 0.9f, "face to face hits harder, " + (before - husk.getHealth()));
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void breadIsShared(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        VowManager.bind(player, Vow.BREAD, bell);
        helper.spawn(EntityType.VILLAGER, new Vec3(9.5, FLOOR, 5.5));
        EventHooks.onItemUseFinish(player, new ItemStack(Items.BREAD), 0, ItemStack.EMPTY);
        helper.assertValueEqual(book.get(Vow.BREAD).strands(), 3, "shared bread");
        player.level().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, player.getBoundingBox().inflate(9)).forEach(Entity::discard);
        EventHooks.onItemUseFinish(player, new ItemStack(Items.BREAD), 0, ItemStack.EMPTY);
        helper.assertValueEqual(book.get(Vow.BREAD).strands(), 2, "lonely bread");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 320)
    public static void brokenWordMayBeHeard(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        VowManager.bind(player, Vow.LANTERN, bell);
        VowManager.bind(player, Vow.HOME, bell);
        breakVow(player, Vow.LANTERN);
        helper.assertValueEqual(book.broken(), List.of(Vow.LANTERN), "word is broken");
        helper.assertValueEqual(book.boon(Vow.HOME), 0f, "other boons fall silent");
        BrokenWordEntity word = BrokenWordEntity.rise(player, Vow.LANTERN);
        helper.assertTrue(BrokenWordEntity.of(player) == word, "word finds its owner");
        player.setShiftKeyDown(true);
        helper.onEachTick(() -> {
            if (!word.isRemoved()) {
                if (word.distanceTo(player) > 6) {
                    word.moveTo(player.getX(), player.getY(), player.getZ() + 4, 180, 0);
                }
                player.lookAt(EntityAnchorArgument.Anchor.EYES, word.getBoundingBox().getCenter());
            }
        });
        helper.runAtTickTime(100, () -> helper.assertTrue(word.heard() > 0.4f && player.getHealth() == player.getMaxHealth(), "it speaks, does not strike"));
        helper.succeedWhen(() -> {
            helper.assertTrue(book.broken().isEmpty() && word.isRemoved(), "word must leave, heard " + word.heard());
            helper.assertTrue(book.boon(Vow.HOME) > 0, "boon returns");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void killedWordTakesNotch(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        VowTestAccess.notch(book, Vow.EYES, 2);
        VowManager.bind(player, Vow.EYES, bell);
        breakVow(player, Vow.EYES);
        BrokenWordEntity word = BrokenWordEntity.rise(player, Vow.EYES);
        word.hurt(player.damageSources().playerAttack(player), 1000);
        helper.assertTrue(book.broken().isEmpty() && book.notches(Vow.EYES) == 1, "debt is closed, one notch is gone");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void vowsSurviveSaving(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        VowManager.bind(player, Vow.TREE, bell);
        VowManager.bind(player, Vow.HOME, bell);
        VowTestAccess.notch(book, Vow.BREAD, 2);
        breakVow(player, Vow.TREE);
        WardenData.get(player).setHushes(21);
        var saved = WardenData.CODEC.encodeStart(NbtOps.INSTANCE, WardenData.get(player)).getOrThrow();
        WardenData loaded = WardenData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(loaded.vows().get(Vow.HOME).bell().pos().equals(bell) && loaded.vows().notches(Vow.BREAD) == 2
                && loaded.vows().broken().equals(List.of(Vow.TREE)) && loaded.vows().rest(Vow.TREE) > 0 && loaded.hushes() == 21, "all must be kept");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void voicelessLiveBySilence(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.VOICELESS);
        WardenData data = WardenData.get(player);
        bell(helper);
        helper.assertValueEqual(ModAbilities.of(Attunement.VOICELESS).size(), 5, "abilities");
        helper.assertFalse(VowManager.swear(player, Vow.HOME), "no voice, no vow");
        data.setEnergy(10);
        for (int i = 0; i < 21; i++) {
            Silence.tick(player, data);
        }
        helper.assertTrue(Math.abs(data.energy() - 10 - Silence.STILL) < 1, "stillness gathers silence, " + data.energy());
        data.setEnergy(0);
        ResonanceManager.tick(player);
        helper.assertFalse(player.hasEffect(ModEffects.EXHAUSTION), "silence never exhausts");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void strikeUnawareIsStronger(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.VOICELESS);
        WardenData data = WardenData.get(player);
        data.setHushes(4);
        Husk unaware = target(helper, 8.5, 6);
        Husk alert = target(helper, 11, 6);
        alert.setTarget(player);
        alert.setYHeadRot(150);
        strike(player, unaware);
        strike(player, alert);
        helper.assertTrue(200 - unaware.getHealth() > (200 - alert.getHealth()) * 1.4f, "unaware takes more");
        helper.assertTrue(data.hushes() == 5 && Silence.degree(data.hushes()) == 1, "first degree reached");
        strike(player, unaware);
        helper.assertValueEqual(data.hushes(), 5, "one foe counts once");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void woolBallMuffles(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.VOICELESS);
        WardenData data = WardenData.get(player);
        Husk husk = target(helper, 8.5, 9);
        husk.setTarget(player);
        cast(helper, player, ModAbilities.WOOL_BALL.get());
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(husk.hasEffect(ModEffects.MUFFLED) && husk.getHealth() < 200 && husk.getTarget() == null, "foe is wrapped");
            husk.setTarget(player);
            helper.assertTrue(husk.getTarget() == null, "muffled foe cannot find the player");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 80)
    public static void footstepsLeadAway(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.VOICELESS);
        WardenData data = WardenData.get(player);
        Husk husk = target(helper, 11, 6);
        double start = husk.getZ();
        cast(helper, player, ModAbilities.FOOTSTEPS.get());
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(husk.getZ() > start + 2, "foe follows the sound, moved " + (husk.getZ() - start));
            husk.setTarget(player);
            helper.assertTrue(husk.getTarget() == null, "lured foe ignores the player");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void nookStopsArrowsAndBlasts(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.VOICELESS);
        WardenData data = WardenData.get(player);
        Husk husk = target(helper, 8.5, 14);
        cast(helper, player, ModAbilities.NOOK.get());
        helper.runAtTickTime(4, () -> {
            Arrow arrow = new Arrow(helper.getLevel(), husk, new ItemStack(Items.ARROW), null);
            arrow.moveTo(player.getX(), player.getY() + 1, player.getZ() + 9);
            arrow.setDeltaMovement(0, 0.1, -1);
            helper.getLevel().addFreshEntity(arrow);
            helper.getLevel().explode(null, player.getX() + 1, player.getY(), player.getZ() + 1, 3, Level.ExplosionInteraction.NONE);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "nook keeps its owner whole");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void sidestepLandsBehind(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.VOICELESS);
        WardenData data = WardenData.get(player);
        Husk husk = target(helper, 8.5, 9);
        husk.setYRot(180);
        husk.setYHeadRot(180);
        husk.setTarget(player);
        helper.runAtTickTime(2, () -> {
            cast(helper, player, ModAbilities.SIDESTEP.get());
            helper.assertTrue(player.getZ() > husk.getZ() + 0.8 && Awareness.isBehind(player, husk), "player must be behind");
            helper.assertTrue(husk.getTarget() == null, "foe loses the player");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 140)
    public static void greatHushReturnsAllNoise(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.VOICELESS);
        WardenData data = WardenData.get(player);
        Husk husk = target(helper, 8.5, 6);
        cast(helper, player, ModAbilities.GREAT_HUSH.get());
        helper.runAtTickTime(5, () -> strike(player, husk));
        helper.runAtTickTime(30, () -> strike(player, husk));
        helper.runAtTickTime(60, () -> helper.assertValueEqual(husk.getHealth(), 200f, "no wound while it is quiet"));
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(200 - husk.getHealth() > 25, "all blows sound at once, " + (200 - husk.getHealth()));
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void bellTakesVoiceForWool(GameTestHelper helper) {
        ServerPlayer player = warden(helper, Attunement.TIDE);
        VowBook book = WardenData.get(player).vows();
        BlockPos bell = bell(helper);
        WardenData data = WardenData.get(player);
        VowManager.bind(player, Vow.BREAD, bell);
        player.getInventory().add(new ItemStack(Items.WHITE_WOOL, 6));
        AttunementRitual.beginSilence(player, bell);
        helper.assertTrue(AttunementRitual.choose(player, Attunement.VOICELESS) && data.isVoiceless(), "voice is given");
        helper.assertValueEqual(player.getInventory().countItem(Items.WHITE_WOOL), 2, "four wool");
        VowManager.step(player);
        helper.assertTrue(data.vows().held().isEmpty() && player.getMaxHealth() == 20, "vows end");
        helper.assertFalse(ExpanseManager.beginGesture(player), "no expanse");
        player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 64));
        AttunementRitual.begin(player, bell);
        helper.assertTrue(AttunementRitual.choose(player, Attunement.POST) && !data.isVoiceless(), "voice may return");
        helper.succeed();
    }
}
