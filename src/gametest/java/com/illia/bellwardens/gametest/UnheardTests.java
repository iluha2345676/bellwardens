package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.unheard.RockingChairEntity;
import com.illia.bellwardens.entity.unheard.Sense;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.entity.unheard.UnheardRank;
import com.illia.bellwardens.entity.unheard.UnheardShot;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.world.UnheardSpawner;
import com.illia.bellwardens.world.VillageDread;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки Нечутих: прийоми, подарунки, вислуховування, видимість, страх сіл і поява. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UnheardTests {
    private static final int FLOOR = 2;

    private UnheardTests() {}

    private static ServerPlayer warden(GameTestHelper helper, double x, double z) {
        ServerPlayer player = CoreTests.player(helper);
        Vec3 spot = helper.absoluteVec(new Vec3(x, FLOOR, z));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.setYHeadRot(0);
        WardenData data = WardenData.get(player);
        data.setAttunement(Attunement.TIDE);
        data.setLevel(20);
        data.setEnergy(data.maxEnergy());
        return player;
    }

    /** Істота, яка сама не шукає цілей: гравці із сусідніх перевірок її не цікавлять. */
    private static Unheard beast(GameTestHelper helper, UnheardKind kind, double x, double z) {
        Unheard unheard = helper.spawn(ModEntities.UNHEARD.get(kind).get(), new Vec3(x, FLOOR, z));
        unheard.targetSelector.removeAllGoals(goal -> true);
        unheard.setPersistenceRequired();
        return unheard;
    }

    private static <T extends Mob> T victim(GameTestHelper helper, EntityType<T> type, double x, double z) {
        T victim = helper.spawn(type, new Vec3(x, FLOOR, z));
        victim.goalSelector.removeAllGoals(goal -> true);
        victim.getBrain().removeAllBehaviors();
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300);
        victim.setHealth(300);
        return victim;
    }

    private static boolean hurt(LivingEntity victim) {
        return victim.getHealth() < victim.getMaxHealth();
    }

    private static void lookAt(ServerPlayer player, Entity target) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    @GameTest(template = "arena", timeoutTicks = 40, batch = "unheard")
    public static void everyUnheardHasLootAndGift(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (UnheardKind kind : UnheardKind.values()) {
            Unheard unheard = ModEntities.UNHEARD.get(kind).get().create(level);
            helper.assertTrue(unheard.getMaxHealth() == (float) kind.health(), "Wrong health: " + kind);
            helper.assertFalse(kind.gift().isEmpty(), "Nothing to ask for: " + kind);
            LootTable table = level.getServer().reloadableRegistries().getLootTable(unheard.getLootTable());
            helper.assertTrue(table != LootTable.EMPTY, "No loot: " + kind);
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40, batch = "unheard")
    public static void bestiarySurvivesSaving(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 3.5);
        WardenData data = WardenData.get(player);
        float before = data.maxEnergy();
        data.bestiary().addHeard(UnheardKind.KETTLE);
        data.bestiary().addSilenced(UnheardKind.MATCH);
        helper.assertTrue(data.maxEnergy() > before, "A heard promise must widen the bell");
        WardenData copy = WardenData.CODEC.parse(NbtOps.INSTANCE, WardenData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
        helper.assertTrue(copy.bestiary().heard(UnheardKind.KETTLE) == 1 && copy.bestiary().silenced(UnheardKind.MATCH) == 1
                && copy.bestiary().metCount() == 2, "The bestiary was lost");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40, batch = "unheard")
    public static void clarityGrowsWithSense(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 1.5);
        Unheard near = beast(helper, UnheardKind.MITTEN, 7.5, 9.5);
        helper.assertTrue(Sense.clarity(player, near) >= 1, "A warden must sense a whisper eight blocks away");
        double standing = Sense.range(player, UnheardRank.WHISPER);
        player.setShiftKeyDown(true);
        helper.assertTrue(Sense.range(player, UnheardRank.WHISPER) == standing * 2, "Listening must double the range");
        player.setShiftKeyDown(false);
        WardenData.get(player).setAttunement(null);
        helper.assertTrue(Sense.clarity(player, near) == 0, "The deaf must see only a flicker");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 200, batch = "unheard")
    public static void giftAndListeningLetItGo(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 3.5);
        Unheard kite = beast(helper, UnheardKind.KITE, 7.5, 6.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STRING, 3));
        kite.interact(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(kite.isCalm(), "One string is not enough");
        kite.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(kite.isCalm() && player.getMainHandItem().getCount() == 1, "Two strings must calm the kite");
        player.setShiftKeyDown(true);
        helper.onEachTick(() -> lookAt(player, kite));
        helper.succeedWhen(() -> {
            helper.assertTrue(kite.isRemoved(), "The kite must leave");
            helper.assertTrue(WardenData.get(player).bestiary().heard(UnheardKind.KITE) == 1, "Not written down");
            helper.assertFalse(helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8)).isEmpty(), "No thanks left");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "unheard")
    public static void blowBreaksTheCalm(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 3.5);
        Unheard mitten = beast(helper, UnheardKind.MITTEN, 7.5, 6.5);
        mitten.accept(player, new ItemStack(Items.WHITE_WOOL));
        helper.assertTrue(mitten.isCalm(), "Wool must calm the mitten");
        mitten.hurt(helper.getLevel().damageSources().playerAttack(player), 1);
        helper.assertFalse(mitten.isCalm(), "A blow must break the calm");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "unheard")
    public static void killingIsWrittenDown(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 3.5);
        int xp = WardenData.get(player).xp();
        Unheard match = beast(helper, UnheardKind.MATCH, 7.5, 6.5);
        match.hurt(helper.getLevel().damageSources().playerAttack(player), 100);
        helper.assertTrue(WardenData.get(player).bestiary().silenced(UnheardKind.MATCH) == 1, "Not counted");
        helper.assertTrue(WardenData.get(player).xp() > xp, "No experience");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 200, batch = "unheard")
    public static void matchFlaresAndBurnsOut(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.MATCH, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 5.0);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(victim.isOnFire() && unheard.gauge() > 0, "The match must set fire and burn out"));
    }

    @GameTest(template = "arena", timeoutTicks = 240, batch = "unheard")
    public static void mittenClingsUntilHit(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.MITTEN, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 6.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "The mitten must cling"));
    }

    @GameTest(template = "arena", timeoutTicks = 240, batch = "unheard")
    public static void keyLocksHeldItem(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 7.5, 6.5);
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Unheard key = beast(helper, UnheardKind.KEY, 7.5, 3.5);
        key.setTarget(player);
        helper.succeedWhen(() -> helper.assertTrue(player.getCooldowns().isOnCooldown(Items.IRON_SWORD), "The key must lock the sword"));
    }

    @GameTest(template = "arena", timeoutTicks = 240, batch = "unheard")
    public static void inkwellBlinds(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.INKWELL, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 10.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(victim.hasEffect(MobEffects.BLINDNESS), "Ink must darken the sight"));
    }

    @GameTest(template = "arena", timeoutTicks = 300, batch = "unheard")
    public static void rockingChairCharges(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.ROCKING_CHAIR, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 8.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(unheard.phase() == Unheard.Phase.ACT && hurt(victim), "The chair must hit while charging"));
    }

    @GameTest(template = "arena", timeoutTicks = 300, batch = "unheard")
    public static void kiteTossesUp(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.KITE, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 8.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim) && victim.getDeltaMovement().y > 0.2, "The kite must toss its prey"));
    }

    @GameTest(template = "arena", timeoutTicks = 300, batch = "unheard")
    public static void carouselHorseCharges(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.CAROUSEL_HORSE, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 8.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim), "The horse must run through the middle"));
    }

    @GameTest(template = "arena", timeoutTicks = 400, batch = "unheard")
    public static void waterCoolsTheKettle(GameTestHelper helper) {
        Unheard kettle = beast(helper, UnheardKind.KETTLE, 7.5, 3.5);
        Villager victim = victim(helper, EntityType.VILLAGER, 7.5, 6.5);
        kettle.setTarget(victim);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(kettle.gauge() > 0.5f, "The kettle must heat up"))
                .thenExecute(() -> {
                    kettle.setTarget(null);
                    kettle.setNoAi(false);
                    helper.setBlock(BlockPos.containing(helper.relativeVec(kettle.position())), Blocks.WATER);
                })
                .thenExecuteAfter(30, () -> helper.assertTrue(kettle.gauge() < 0.45f, "Water must cool it"))
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 400, batch = "unheard")
    public static void kettleBoilsOver(GameTestHelper helper) {
        Unheard kettle = beast(helper, UnheardKind.KETTLE, 7.5, 3.5);
        Villager victim = victim(helper, EntityType.VILLAGER, 7.5, 6.5);
        kettle.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(kettle.phase() == Unheard.Phase.ACT && hurt(victim), "The kettle must boil over"));
    }

    @GameTest(template = "arena", timeoutTicks = 300, batch = "unheard")
    public static void wardrobeWaitsLikeFurniture(GameTestHelper helper) {
        Unheard wardrobe = beast(helper, UnheardKind.WARDROBE, 7.5, 3.5);
        Vec3 stand = wardrobe.position();
        ServerPlayer player = warden(helper, 7.5, 13.5);
        helper.startSequence()
                .thenExecuteAfter(40, () -> helper.assertTrue(wardrobe.gauge() == 0 && wardrobe.position().distanceTo(stand) < 0.1, "Furniture does not walk"))
                .thenExecute(() -> {
                    Vec3 spot = helper.absoluteVec(new Vec3(7.5, FLOOR, 6));
                    player.moveTo(spot.x, spot.y, spot.z, 180, 0);
                })
                .thenExecuteAfter(15, () -> helper.assertTrue(wardrobe.gauge() == 1, "It must open when someone comes close"))
                .thenSucceed();
    }

    @GameTest(template = "arena", timeoutTicks = 260, batch = "unheard")
    public static void lighthouseBeamPassesOverTheLow(GameTestHelper helper) {
        Unheard lighthouse = beast(helper, UnheardKind.LIGHTHOUSE, 7.5, 7.5);
        Villager tall = victim(helper, EntityType.VILLAGER, 7.5, 12.5);
        Cow low = victim(helper, EntityType.COW, 12.5, 7.5);
        low.setTarget(lighthouse);
        lighthouse.goalSelector.getAvailableGoals().removeIf(goal -> goal.getGoal() instanceof MeleeAttackGoal);
        lighthouse.setTarget(tall);
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(hurt(tall), "The beam must hit the one who stands");
            helper.assertFalse(hurt(low), "The beam must pass over the low");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 300, batch = "unheard")
    public static void accordionLandsWithAWave(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.ACCORDION, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 9.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim), "The accordion must land on its prey"));
    }

    @GameTest(template = "arena", timeoutTicks = 400, batch = "unheard")
    public static void windmillPullsThenBlows(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.WINDMILL, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 10.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(unheard.gauge() < 0 && hurt(victim), "The windmill must pull in, hurt, then blow"));
    }

    @GameTest(template = "arena", timeoutTicks = 400, batch = "unheard")
    public static void bridgeHurtsFromAfar(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.BRIDGE, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 12.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(hurt(victim), "The bridge must reach its prey"));
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "unheard_choir")
    public static void choirSparesTheClose(GameTestHelper helper) {
        Unheard choir = beast(helper, UnheardKind.CHOIR, 7.5, 3.5);
        choir.goalSelector.getAvailableGoals().removeIf(goal -> goal.getGoal() instanceof MeleeAttackGoal);
        Villager far = victim(helper, EntityType.VILLAGER, 7.5, 13);
        Cow close = victim(helper, EntityType.COW, 7.5, 6);
        close.setTarget(choir);
        choir.setTarget(far);
        // Хвилі котяться по землі, а тут цікавить останній голос, тож обоє в повітрі.
        far.setNoGravity(true);
        close.setNoGravity(true);
        far.setPos(far.position().add(0, 1, 0));
        close.setPos(close.position().add(0, 1, 0));
        helper.succeedWhen(() -> {
            helper.assertTrue(far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "The last voice must reach the far one");
            helper.assertFalse(close.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "The close one must be safe");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 300, batch = "unheard_table")
    public static void longTableInvitesChairs(GameTestHelper helper) {
        Unheard unheard = beast(helper, UnheardKind.LONG_TABLE, 7.5, 3.5);
        LivingEntity victim = victim(helper, EntityType.VILLAGER, 7.5, 12.5);
        unheard.setTarget(victim);
        helper.succeedWhen(() -> helper.assertTrue(!helper.getLevel().getEntitiesOfClass(RockingChairEntity.class, unheard.getBoundingBox().inflate(6)).isEmpty(), "The table must invite chairs"));
    }

    @GameTest(template = "arena", timeoutTicks = 400, batch = "unheard_table")
    public static void longTableServesPlates(GameTestHelper helper) {
        Unheard table = beast(helper, UnheardKind.LONG_TABLE, 7.5, 3.5);
        Villager victim = victim(helper, EntityType.VILLAGER, 7.5, 11.5);
        table.setTarget(victim);
        helper.succeedWhen(() -> helper.assertFalse(helper.getLevel().getEntitiesOfClass(UnheardShot.class, table.getBoundingBox().inflate(10)).isEmpty(), "No plates"));
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "unheard")
    public static void dreadFallsWhenTheBellRings(GameTestHelper helper) {
        VillageDread dread = new VillageDread();
        BlockPos village = new BlockPos(5000, 64, 5000);
        dread.visit(village, 0);
        dread.change(village, 60);
        helper.assertTrue(dread.at(village.offset(30, 0, 0)) == 80, "Neighbours share the dread");
        helper.assertTrue(dread.ring(village, 0) && dread.at(village) == 55, "The bell must calm the village");
        helper.assertFalse(dread.ring(village, 0), "Only once a day");
        dread.visit(village, 3);
        helper.assertTrue(dread.at(village) > 55 && dread.ring(village, 3), "Nights must frighten, a new day lets it ring again");
        helper.assertTrue(dread.at(village.offset(500, 0, 0)) == 0, "Far lands do not know it");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "unheard")
    public static void ranksGrowWithDread(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7);
        boolean deep = false;
        for (int i = 0; i < 3000; i++) {
            helper.assertTrue(UnheardSpawner.pick(random, false, 100, 50).rank().ordinal() <= 1, "The wild is quiet");
            helper.assertTrue(UnheardSpawner.pick(random, true, 0, 5).rank() == UnheardRank.WHISPER, "A calm village hears only whispers");
            helper.assertTrue(UnheardSpawner.pick(random, true, 100, 5).rank() != UnheardRank.DEEP, "The Deep waits for a skilled warden");
            deep |= UnheardSpawner.pick(random, true, 100, 30).rank() == UnheardRank.DEEP;
        }
        helper.assertTrue(deep, "The Deep must answer a terrified village");
        helper.succeed();
    }
}
